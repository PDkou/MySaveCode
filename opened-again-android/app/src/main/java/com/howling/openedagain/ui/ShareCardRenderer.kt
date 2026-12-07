package com.howling.openedagain.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.howling.openedagain.R
import com.howling.openedagain.core.DetectedIncident
import com.howling.openedagain.core.IncidentType
import com.howling.openedagain.core.Rarity
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Renders a shareable incident card as a TCG-style ("Pokemon/Yu-Gi-Oh
 * card") trading-card bitmap.
 *
 * This is a straight Kotlin port of the confirmed Python/PIL mockup
 * (`sim_tcg_v16.py`, iterated to final with the director over many rounds
 * and confirmed with "좋아 일단 이걸로 확정지어보자") -- see
 * `docs/CARD_LAYOUT_SPEC.md` for the coordinate spec and `CardStyle.kt`
 * for the per-rarity color/foil-title spec. Both files are the actual
 * single source of truth; this class only turns them into Canvas calls.
 *
 * ARCHITECTURE: earlier attempts asked GPT to bake the whole card
 * (header/art/info panel geometry included) into one image per rarity,
 * which cannot reproduce identical internal layout across 5 separate
 * generations ("카드마다 사이즈가 다 틀리다"). The fix the director landed
 * on: `cards/frame_bg/<rarity>.webp` is now ONLY an atmospheric
 * background + border -- no baked panels -- and every piece of actual
 * content (art window, header/info panels, chip, title, emblem, case tag,
 * logo) is drawn by this class at fixed coordinates from [CardLayout],
 * identical across all 5 rarities, then uniformly scaled to fit whatever
 * output [Format] is requested. Only the color inputs
 * (`CardStyle.tcgPalette`/`foilTitle`) and the frame/medallion image
 * assets vary by rarity.
 */
class ShareCardRenderer(private val context: Context) {
    enum class Format(val width: Int, val height: Int) { SQUARE(1080, 1080), STORY(1080, 1920) }

    /**
     * The card's own fixed geometry, 1:1 with `GEOMETRY` in sim_tcg_v16.py
     * and the coordinate table in docs/CARD_LAYOUT_SPEC.md. Native canvas
     * is 1024x1536 -- every rarity uses these exact numbers; only the
     * uniform `scale` factor computed in [drawTcgCard] changes per [Format].
     */
    private object CardLayout {
        const val W = 1024f
        const val H = 1536f
        val HEADER = RectF(97f, 200f, 925f, 309f)
        // v0.111: director felt the gap between the art window and the info
        // panel was too empty ("그림과 텍스트박스에 여백이 안생기게"). Ported
        // from index.html's own v0.110 fix -- grew ART's bottom from 935 to
        // 1075 (left/top/right unchanged), leaving INFO untouched, matching
        // the same web CSS change: .tcg-art height 40.4%->49.5% (bottom
        // 60.9%->70% of the 1536-tall card = 1075px), shrinking the dead gap
        // before INFO from ~11.8% to ~2.7%. Keeps the in-app detail view and
        // this shared card PNG back in sync after v0.110 deliberately left
        // this file alone to apply the web fix first.
        val ART = RectF(103f, 315f, 919f, 1075f)
        val INFO = RectF(97f, 1116f, 925f, 1385f)
        const val EMBLEM_CX = 508f
        const val EMBLEM_CY = 125f
        const val EMBLEM_D = 162f
    }

    fun render(
        incident: DetectedIncident,
        title: String,
        punchline: String,
        detail: String,
        format: Format,
        lang: String = "ko"
    ): Bitmap {
        val rarity = incident.rarity
        val opal = CardStyle.isOpalHidden(incident.type)
        val bitmap = Bitmap.createBitmap(format.width, format.height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Full-bleed outer backdrop, independent of the card face itself --
        // unchanged from the pre-redesign renderer (docs/ASSET_REQUESTS_FOR_DESIGN.md #4).
        val backdrop = assetBitmap(backgroundAsset(rarity, opal, format))
            ?: assetBitmap(commonBackgroundAsset(format))
        if (backdrop != null) {
            drawCover(c, backdrop, RectF(0f, 0f, format.width.toFloat(), format.height.toFloat()), paint)
        } else {
            c.drawColor(Color.rgb(250, 245, 232))
        }

        // The TCG card itself renders edge-to-edge within `rect` (matching
        // the confirmed mockup 1:1 aside from uniform scale) -- STORY
        // reserves 330px top/bottom outside `rect` for Instagram's own
        // overlaid UI (progress bar, username, reply box); SQUARE just
        // needs a small margin so the card isn't flush with the canvas edge.
        val margin = if (format == Format.STORY) 78f else 50f
        val outerTop = if (format == Format.STORY) 330f else 50f
        val outerBottom = if (format == Format.STORY) format.height - 330f else format.height - 50f
        val rect = cardAlignedRect(margin, outerTop, format.width - margin, outerBottom)

        drawTcgCard(c, paint, rect, incident, title, detail, punchline, lang, opal)
        return bitmap
    }

    // v0.38: director feedback -- tapping the share button silently saved a
    // permanent copy into the public Pictures gallery via MediaStore before
    // the share sheet even opened, regardless of whether the user actually
    // picked a target (or backed out). Write to a private cache file and
    // hand the OS share sheet a FileProvider content:// Uri instead --
    // nothing lands in the user's gallery unless *they* explicitly choose a
    // save/download target inside that sheet. A single fixed filename
    // (overwritten every share) avoids letting this cache grow unbounded,
    // since these files were never meant to be kept.
    fun saveAndShare(bitmap: Bitmap, chooserTitle: String) {
        val dir = File(context.cacheDir, "shares").apply { mkdirs() }
        val file = File(dir, "share_card.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    // -- the card itself ---------------------------------------------------

    /**
     * Draws the whole TCG card into [rect], scaled uniformly from the
     * [CardLayout] geometry (native 1024x1536) -- one `scale` factor for
     * every element, never a per-element recomputation (CARD_LAYOUT_SPEC.md
     * principle #3). Layer order matches sim_tcg_v16.py's render() exactly:
     * frame bg -> art -> emblem glow (fx) -> header panel -> rarity chip ->
     * title -> info panel -> stat/quote/diamond -> case tag + logo -> emblem
     * medallion + symbol (or HIDDEN's bespoke glyph treatment).
     */
    private fun drawTcgCard(
        c: Canvas,
        paint: Paint,
        rect: RectF,
        incident: DetectedIncident,
        title: String,
        stat: String,
        quote: String,
        lang: String,
        opal: Boolean
    ) {
        val rarity = incident.rarity
        val pal = CardStyle.tcgPalette(rarity)
        val scale = rect.width() / CardLayout.W
        fun sx(v: Float) = rect.left + v * scale
        fun sy(v: Float) = rect.top + v * scale
        fun s(v: Float) = v * scale

        val header = RectF(sx(CardLayout.HEADER.left), sy(CardLayout.HEADER.top), sx(CardLayout.HEADER.right), sy(CardLayout.HEADER.bottom))
        val art = RectF(sx(CardLayout.ART.left), sy(CardLayout.ART.top), sx(CardLayout.ART.right), sy(CardLayout.ART.bottom))
        val info = RectF(sx(CardLayout.INFO.left), sy(CardLayout.INFO.top), sx(CardLayout.INFO.right), sy(CardLayout.INFO.bottom))
        val ecx = sx(CardLayout.EMBLEM_CX)
        val ecy = sy(CardLayout.EMBLEM_CY)
        val ed = s(CardLayout.EMBLEM_D)

        // v0.112: director picked "메이플스토리체" (Maplestory) as the app's
        // cute display font, applied in index.html's web views via
        // @font-face. This renderer is a separate Canvas text pipeline that
        // never reads CSS, so it needs its own font load to keep the shared
        // card PNG visually consistent with the in-app card -- res/font/
        // only has 2 static weights (bold/light), so both of the old bold
        // system faces (serif bold for titles, sans-serif bold for case/
        // chip labels) now point at the same maplestory_bold resource, and
        // the old serif-normal stat label face maps to maplestory_light.
        // Falls back to the previous system typefaces if the font resource
        // somehow fails to load rather than crashing card generation.
        //
        // v0.116: Maplestory has zero Japanese glyphs (confirmed when the
        // director asked what JP text was actually rendering in -- it was
        // silently falling back to the system's default CJK font). Director
        // picked Zen Maru Gothic (Medium) as the JP equivalent after a
        // side-by-side candidate review, applied in index.html via its own
        // @font-face. Mirrored here the same way v0.112 synced Maplestory:
        // when lang=="ja", all three roles load zen_maru_gothic_medium
        // instead of Maplestory (it's a single-weight font, same tradeoff
        // Maplestory's two weights already make across these three roles).
        val jaTypeface = if (lang == "ja") ResourcesCompat.getFont(context, R.font.zen_maru_gothic_medium) else null
        val titleTypeface = jaTypeface ?: ResourcesCompat.getFont(context, R.font.maplestory_bold) ?: Typeface.create(Typeface.SERIF, Typeface.BOLD)
        val sansBoldTypeface = jaTypeface ?: ResourcesCompat.getFont(context, R.font.maplestory_bold) ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        val statTypeface = jaTypeface ?: ResourcesCompat.getFont(context, R.font.maplestory_light) ?: Typeface.create(Typeface.SERIF, Typeface.NORMAL)

        // 1. Frame background -- pure atmospheric art + border, native
        // aspect already matches `rect`'s (both 1024:1536), so a plain
        // scale-to-fit never crops it.
        assetBitmap(frameBgAsset(rarity))?.let { c.drawBitmap(it, null, rect, paint) }

        // 2. Art window -- cover-fit incident illustration, rounded, with
        // a glow-colored outline stroke.
        val artRadius = s(30f)
        assetBitmap(incidentIllustrationAsset(incident.type, rarity))?.let { illo ->
            val artPath = Path().apply { addRoundRect(art, artRadius, artRadius, Path.Direction.CW) }
            c.save()
            c.clipPath(artPath)
            drawCover(c, illo, art, paint)
            c.restore()
        }
        paint.reset(); paint.isAntiAlias = true
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = s(3f)
        paint.color = pal.glow
        c.drawRoundRect(art, artRadius, artRadius, paint)

        // 3. Emblem glow -- drawn BEFORE the header panel: its blur radius
        // reaches down past the emblem into the header's own y-range, and a
        // radial glow drawn AFTER an opaque-ish panel it overlaps paints a
        // visible haze on top of it (found in the mockup, fixed by draw order).
        if (pal.fx >= 1) radialGlow(c, ecx, ecy, ed * 0.85f, pal.glow, s(22f), 140)
        if (pal.fx >= 2) radialGlow(c, ecx, ecy, ed * 1.3f, pal.glow, s(40f), 90)

        // 4. Header panel -- translucent, identical box every rarity.
        val headerAlpha = if (rarity == Rarity.HIDDEN) 210 else 235
        translucentPanel(c, header, s(22f), pal.panel, headerAlpha, pal.glow, s(2f))

        // 5. Rarity label chip. All 5 rarities get a filled pill in the
        // rarity's own color (director: "노멀도 레어도 [칩] 해줘"); HIDDEN
        // gets a fancier gradient-filled version with flanking sparkles
        // ("가장 얻기 힘든거니까 좀 더 화려하게").
        val rarityTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBoldTypeface
            textSize = s(22f)
        }
        // v0.150: director caught a native/web parity gap by comparing a
        // shared PNG against the same incident's in-app detail view --
        // index.html's own label is `opal?'HIDDEN 02':'HIDDEN 01'` for
        // HIDDEN (distinguishing the two visual sub-families, see
        // CardStyle.isOpalHidden's own doc), but this just used the bare
        // `rarity.name` ("HIDDEN", no suffix) since `opal` was computed in
        // render() and never threaded through to here.
        val labelText = if (rarity == Rarity.HIDDEN) (if (opal) "HIDDEN 02" else "HIDDEN 01") else rarity.name
        val lw = rarityTextPaint.measureText(labelText)
        val chip = RectF(sx(CardLayout.HEADER.left + 26f), sy(CardLayout.HEADER.top + 15f), sx(CardLayout.HEADER.left + 26f) + lw + s(20f), sy(CardLayout.HEADER.top + 15f) + s(26f))
        val chipRadius = s(13f)
        if (rarity == Rarity.HIDDEN) {
            val gradientColors = intArrayOf(Color.rgb(70, 190, 210), Color.rgb(225, 252, 255), Color.rgb(90, 210, 225))
            val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(chip.left, 0f, chip.right, 0f, gradientColors, null, Shader.TileMode.CLAMP)
            }
            c.drawRoundRect(chip, chipRadius, chipRadius, chipPaint)
            paint.reset(); paint.isAntiAlias = true
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = s(2f)
            paint.color = Color.rgb(235, 255, 255)
            c.drawRoundRect(chip, chipRadius, chipRadius, paint)
            val sparkColor = Color.rgb(210, 245, 250)
            drawStar(c, chip.left - s(12f), (chip.top + chip.bottom) / 2f, s(6f), sparkColor)
            drawStar(c, chip.right + s(12f), (chip.top + chip.bottom) / 2f, s(6f), sparkColor)
        } else {
            paint.reset(); paint.isAntiAlias = true
            paint.style = Paint.Style.FILL
            paint.color = pal.glow
            c.drawRoundRect(chip, chipRadius, chipRadius, paint)
        }
        rarityTextPaint.color = pal.chipTextColor
        drawTextTopLeft(c, labelText, chip.left + s(10f), chip.top + s(3f), rarityTextPaint)

        // 6. Title -- foil (glow + outline + gradient fill) for EPIC and up,
        // plain flat ink for NORMAL/RARE.
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = titleTypeface
            textSize = s(50f)
        }
        // v0.47: director feedback -- unlike stat/quote below (already
        // wrapLines()'d), the title never wrapped or shrank, so a long
        // enough incident name could measure wider than the header panel
        // and spill past its right edge. Not wrapped to a 2nd line instead
        // -- the header panel isn't tall enough to fit two lines at a
        // readable size without overlapping the art window underneath it
        // -- shrink the single line down until it measures inside the
        // panel, with a floor so an absurd name still renders instead of
        // shrinking to nothing. titleTop is a fixed anchor independent of
        // text size, so a smaller line still sits correctly inside the panel.
        val titleMaxWidth = s(CardLayout.HEADER.width() - 52f)
        while (titlePaint.measureText(title) > titleMaxWidth && titlePaint.textSize > s(28f)) {
            titlePaint.textSize -= s(2f)
        }
        val foil = CardStyle.foilTitle(rarity)
        val titleX = sx(CardLayout.HEADER.left + 26f)
        val titleTop = sy(CardLayout.HEADER.top + 46f)
        if (foil != null) {
            drawFoilText(c, titleX, titleTop, title, titlePaint, foil.colors, foil.outline, foil.glow, foil.vertical, s(4f), s(5f))
        } else {
            titlePaint.color = pal.text
            drawTextTopLeft(c, title, titleX, titleTop, titlePaint)
        }

        // 7. Info panel.
        translucentPanel(c, info, s(24f), pal.panel, headerAlpha, pal.glow, s(2f))
        val statPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = statTypeface
            textSize = s(28f)
            color = pal.text
        }
        // v0.146: code-review finding -- this used to be a single
        // drawTextTopLeft() call with no width check at all (unlike the
        // title, which shrinks, and the quote right below, which wraps).
        // Any incident whose detail(i) sentence is long enough ran straight
        // off the panel's right edge. Give it the same wrapLines()
        // treatment as the quote, and advance the quote's own start
        // position by however many lines that actually took instead of a
        // position baked in for exactly one line.
        val statWrapWidth = s(CardLayout.INFO.width() - 52f)
        val statLines = wrapLines(stat, statPaint, statWrapWidth)
        val statLineHeight = s(32f)
        var statY = sy(CardLayout.INFO.top + 26f)
        for (line in statLines) {
            drawTextTopLeft(c, line, sx(CardLayout.INFO.left + 26f), statY, statPaint)
            statY += statLineHeight
        }

        val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = titleTypeface
            textSize = s(36f)
            color = pal.text
        }
        val wrapWidth = s(CardLayout.INFO.width() - 52f)
        val quoteLines = wrapLines("“$quote”", quotePaint, wrapWidth)
        var qy = statY + s(10f)
        val lineHeight = s(44f)
        for (line in quoteLines) {
            drawTextTopLeft(c, line, sx(CardLayout.INFO.left + 26f), qy, quotePaint)
            qy += lineHeight
        }
        val diamondCx = (info.left + info.right) / 2f
        val diamondCy = qy + s(22f)
        val dr = s(7f)
        paint.reset(); paint.isAntiAlias = true
        paint.style = Paint.Style.FILL
        paint.color = pal.text
        val diamondPath = Path().apply {
            moveTo(diamondCx, diamondCy - dr)
            lineTo(diamondCx + dr, diamondCy)
            lineTo(diamondCx, diamondCy + dr)
            lineTo(diamondCx - dr, diamondCy)
            close()
        }
        c.drawPath(diamondPath, paint)

        // 8. Case tag + logo, footer row inside the info panel.
        // v0.146: code-review finding -- this was a fixed "CASE #4821"
        // placeholder carried over unchanged from every mockup render, so
        // the shared PNG always contradicted the real number index.html's
        // own card()/detailPage() just showed in-app (caseNo(i) there).
        // caseNo() is a pure, deterministic function of the incident type
        // string alone (sum of char codes * 17 mod 10000) -- no new data
        // needs crossing the JS bridge, so this just ports that exact
        // formula to recompute the same number natively from
        // incident.type.name.
        val caseTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansBoldTypeface
            textSize = s(22f)
            color = pal.text
        }
        // v0.149: CHRISTMAS_SPECIAL gets a fixed "XMAS" case tag instead of
        // the usual hashed number -- it's a one-off seasonal card, not a
        // detected pattern, so a real-looking CASE# would be misleading.
        // index.html's own caseNo(i) must special-case it the same way.
        val caseText = if (incident.type == IncidentType.CHRISTMAS_SPECIAL) "CASE #XMAS"
            else "CASE #${caseNo(incident.type.name)}"
        val caseTextWidth = caseTextPaint.measureText(caseText)
        val caseBox = RectF(
            sx(CardLayout.INFO.left + 46f), sy(CardLayout.INFO.bottom - 58f),
            sx(CardLayout.INFO.left + 46f) + caseTextWidth + s(28f), sy(CardLayout.INFO.bottom - 58f) + s(40f)
        )
        paint.reset(); paint.isAntiAlias = true
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = s(2f)
        paint.color = pal.glow
        c.drawRoundRect(caseBox, s(10f), s(10f), paint)
        drawTextTopLeft(c, caseText, caseBox.left + s(14f), caseBox.top + s(8f), caseTextPaint)

        // v0.38: director feedback -- switching the app's in-app language to
        // Japanese still put the Korean wordmark on the share card, because
        // this lookup ignored the `lang` param entirely and always loaded
        // logo_ko.png. `lang` is the in-app selected language passed all the
        // way from NativeBridge.shareIncident() (see render()'s doc), not the
        // device locale -- matches the same lang source index.html's own
        // header() logo swap already uses.
        val logoAsset = if (lang == "ja") "logo/logo_jp.webp" else "logo/logo_ko.webp"
        assetBitmap(logoAsset)?.let { logo ->
            val maxW = s(140f); val maxH = s(44f)
            val logoScale = min(maxW / logo.width, maxH / logo.height)
            val lw2 = logo.width * logoScale; val lh2 = logo.height * logoScale
            val lx = info.right - s(24f) - lw2
            val ly = caseBox.top + (s(40f) - lh2) / 2f
            c.drawBitmap(logo, null, RectF(lx, ly, lx + lw2, ly + lh2), paint)
        }

        // 9. Emblem -- medallion shell, size-corrected per rarity so the
        // visible ring reads consistently despite each source PNG having a
        // different own-canvas fill ratio (CardStyle.TcgPalette.medalFix doc).
        val medSize = ed * pal.medalFix
        assetBitmap(medallionAsset(rarity))?.let { medallion ->
            val medRect = RectF(ecx - medSize / 2f, ecy - medSize / 2f, ecx + medSize / 2f, ecy + medSize / 2f)
            c.drawBitmap(medallion, null, medRect, paint)
        }

        if (pal.fx >= 1) {
            emblemSparkles(c, ecx, ecy, medSize * 0.62f, pal.glow, if (pal.fx == 1) 6 else 9, if (pal.fx == 1) 5f to 9f else 6f to 12f)
        }

        val symbolAsset = raritySymbolAsset(rarity)
        if (symbolAsset != null) {
            assetBitmap(symbolAsset)?.let { sym ->
                val symD = ed * 0.5f
                val symScale = min(symD / sym.width, symD / sym.height)
                val sw = sym.width * symScale; val sh = sym.height * symScale
                val symRect = RectF(ecx - sw / 2f, ecy - sh / 2f, ecx + sw / 2f, ecy + sh / 2f)
                c.drawBitmap(sym, null, symRect, paint)
            }
        } else {
            // HIDDEN -- director: "히든 앰블렘이랑 타이틀은 좀 더 히든스럽게".
            // A quiet, mysterious treatment instead of the epic/legendary
            // sparkle-celebration look: a soft double glow ring behind the
            // medallion, a bright core glow behind the glyph, and a scatter
            // of small dots orbiting close to the ring.
            radialGlow(c, ecx, ecy, ed * 1.15f, Color.rgb(30, 120, 150), s(34f), 110)
            val ringR = medSize * 0.62f
            paint.reset(); paint.isAntiAlias = true
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = s(2f)
            paint.color = Color.rgb(120, 220, 235)
            c.drawCircle(ecx, ecy, ringR, paint)
            paint.strokeWidth = s(1f)
            paint.color = Color.argb(120, 120, 220, 235)
            c.drawCircle(ecx, ecy, ringR + s(10f), paint)

            paint.reset(); paint.isAntiAlias = true
            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(200, 240, 245)
            for (i in 0 until 10) {
                val ang = (2 * PI / 10) * i + 0.2
                val px = ecx + (ringR + s(16f)) * cos(ang).toFloat()
                val py = ecy + (ringR + s(16f)) * sin(ang).toFloat() * 0.95f
                c.drawCircle(px, py, s(2f), paint)
            }

            val glyph = "?"
            val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sansBoldTypeface
                textSize = s(90f)
            }
            val gw = glyphPaint.measureText(glyph)
            val glyphX = ecx - gw / 2f
            val glyphTop = ecy - s(55f)
            val glyphBaseline = glyphTop - glyphPaint.ascent()

            val glowPaint = Paint(glyphPaint).apply {
                style = Paint.Style.FILL
                color = Color.rgb(150, 225, 240)
                alpha = 255
                maskFilter = BlurMaskFilter(s(6f), BlurMaskFilter.Blur.NORMAL)
            }
            c.drawText(glyph, glyphX, glyphBaseline, glowPaint)

            glyphPaint.style = Paint.Style.FILL
            glyphPaint.color = Color.rgb(232, 246, 250)
            c.drawText(glyph, glyphX, glyphBaseline, glyphPaint)
        }
    }

    // -- foil text / glow / sparkle helpers --------------------------------

    /**
     * TCG-style foil card-name text: a soft glow behind everything, a solid
     * dark outline (a thick stroke pass), then a gradient fill on top --
     * `Canvas.drawText` only paints glyph pixels regardless of the Paint
     * used, so the gradient fill naturally lands only on the glyphs
     * themselves with no separate masking step (unlike the PIL mockup,
     * which had to rasterize an explicit alpha mask to get the same clip).
     *
     * [vertical] samples the gradient top-to-bottom across the text's own
     * bounding box (every letter shaded identically, for legibility on
     * light EPIC/LEGENDARY panels); otherwise left-to-right (HIDDEN's
     * rainbow sweep, safe against its dark panel -- see CardStyle.kt).
     */
    private fun drawFoilText(
        canvas: Canvas,
        x: Float,
        yTop: Float,
        text: String,
        basePaint: Paint,
        colors: IntArray,
        outlineColor: Int,
        glowColor: Int,
        vertical: Boolean,
        outlineWidth: Float,
        glowBlur: Float
    ) {
        val baseline = yTop - basePaint.ascent()

        val glowPaint = Paint(basePaint).apply {
            style = Paint.Style.FILL
            color = glowColor
            alpha = 200
            maskFilter = BlurMaskFilter(glowBlur, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawText(text, x, baseline, glowPaint)

        val outlinePaint = Paint(basePaint).apply {
            style = Paint.Style.STROKE
            strokeWidth = outlineWidth
            color = outlineColor
            maskFilter = null
            alpha = 255
        }
        canvas.drawText(text, x, baseline, outlinePaint)

        val bounds = Rect()
        basePaint.getTextBounds(text, 0, text.length, bounds)
        val gradientShader = if (vertical) {
            LinearGradient(0f, baseline + bounds.top, 0f, baseline + bounds.bottom, colors, null, Shader.TileMode.CLAMP)
        } else {
            LinearGradient(x + bounds.left, 0f, x + bounds.right, 0f, colors, null, Shader.TileMode.CLAMP)
        }
        val fillPaint = Paint(basePaint).apply {
            style = Paint.Style.FILL
            shader = gradientShader
            maskFilter = null
            alpha = 255
        }
        canvas.drawText(text, x, baseline, fillPaint)
    }

    private fun drawTextTopLeft(canvas: Canvas, text: String, x: Float, yTop: Float, paint: Paint) {
        canvas.drawText(text, x, yTop - paint.ascent(), paint)
    }

    // v0.146: exact port of index.html's caseNo(i) -- `String(Math.abs((i.type
    // ||'CASE').split('').reduce((a,c)=>a+c.charCodeAt(0),0)*17)%10000).
    // padStart(4,'0')`. JS's charCodeAt(0) and Kotlin's Char.code both give
    // the UTF-16 code unit, and every IncidentType name is plain ASCII, so
    // this produces byte-identical output to the in-app JS version for the
    // same type string.
    private fun caseNo(type: String): String {
        val sum = type.sumOf { it.code } * 17
        return (sum % 10000).toString().padStart(4, '0')
    }

    // v0.146: code-review finding -- splitting on " " alone never wraps
    // Japanese (no inter-word spaces), because the old `|| cur.isEmpty()`
    // unconditionally accepted the very first "word" as a trial line no
    // matter how wide it measured -- and for space-less text the whole
    // string IS the first (and only) word. Falls back to breaking by
    // character whenever a single word/line doesn't fit even on its own,
    // which both fixes that case and is the typographically correct way to
    // wrap CJK text (no inter-word spaces to break on in the first place).
    private fun wrapLines(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var cur = ""
        for (w in words) {
            val trial = if (cur.isEmpty()) w else "$cur $w"
            if (paint.measureText(trial) <= maxWidth) {
                cur = trial
                continue
            }
            if (cur.isNotEmpty()) {
                lines.add(cur)
                cur = w
            } else {
                cur = w
            }
            if (paint.measureText(cur) > maxWidth) {
                val broken = breakByChar(cur, paint, maxWidth)
                lines.addAll(broken.dropLast(1))
                cur = broken.last()
            }
        }
        if (cur.isNotEmpty()) lines.add(cur)
        return lines
    }

    private fun breakByChar(text: String, paint: Paint, maxWidth: Float): List<String> {
        val lines = mutableListOf<String>()
        var cur = ""
        for (ch in text) {
            val trial = cur + ch
            if (cur.isEmpty() || paint.measureText(trial) <= maxWidth) {
                cur = trial
            } else {
                lines.add(cur)
                cur = ch.toString()
            }
        }
        lines.add(cur)
        return lines
    }

    // NOTE on all the Paint(...).apply{} blocks in this file: never write
    // `prop = prop` (or `this.prop = prop`) where the RHS name is a bare
    // identifier that also happens to be a Paint property name (color,
    // alpha, strokeWidth, shader, ...) -- inside `apply`, an unqualified
    // name matching the receiver's own property shadows an outer
    // parameter/local of the same name, so the RHS silently reads the
    // receiver's own (unset/copied) value instead of the intended
    // argument. Every helper below deliberately gives its parameters
    // names that can't collide with a Paint property for this reason.
    private fun translucentPanel(canvas: Canvas, box: RectF, radius: Float, fillColor: Int, fillAlpha: Int, outlineColor: Int, outlineWidth: Float) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = fillColor
            alpha = fillAlpha
        }
        canvas.drawRoundRect(box, radius, radius, fillPaint)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = outlineWidth
            color = outlineColor
        }
        canvas.drawRoundRect(box, radius, radius, strokePaint)
    }

    private fun radialGlow(canvas: Canvas, cx: Float, cy: Float, radius: Float, tint: Int, blur: Float, opacity: Int) {
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = tint
            alpha = opacity
            maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle(cx, cy, radius, glowPaint)
    }

    /** An 8-point sparkle-star shape (main axis points at r, diagonals at 0.28r) -- matches sim_tcg_v16.py's draw_star. */
    private fun drawStar(canvas: Canvas, cx: Float, cy: Float, r: Float, fillColor: Int) {
        val path = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.28f, cy - r * 0.28f)
            lineTo(cx + r, cy)
            lineTo(cx + r * 0.28f, cy + r * 0.28f)
            lineTo(cx, cy + r)
            lineTo(cx - r * 0.28f, cy + r * 0.28f)
            lineTo(cx - r, cy)
            lineTo(cx - r * 0.28f, cy - r * 0.28f)
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = fillColor }
        canvas.drawPath(path, paint)
    }

    /** A ring of sparkle stars around the emblem, escalating with fx level -- kept close to the emblem so it doesn't compete with the frame's own border decoration. */
    private fun emblemSparkles(canvas: Canvas, cx: Float, cy: Float, ringR: Float, color: Int, count: Int, sizeRange: Pair<Float, Float>) {
        val alphaColor = Color.argb(235, Color.red(color), Color.green(color), Color.blue(color))
        for (i in 0 until count) {
            val ang = (2 * PI / count) * i + 0.4
            val px = cx + ringR * cos(ang).toFloat()
            val py = cy + ringR * sin(ang).toFloat() * 0.9f
            val r = sizeRange.first + (sizeRange.second - sizeRange.first) * ((i * 37) % 10) / 10f
            drawStar(canvas, px, py, r, alphaColor)
        }
    }

    // -- layout ------------------------------------------------------------

    /** Fits the largest rect of the card's own 1024:1536 aspect inside the given bounds, centered -- the card renders edge-to-edge within this rect. */
    private fun cardAlignedRect(left: Float, top: Float, right: Float, bottom: Float): RectF {
        val cardAspect = CardLayout.W / CardLayout.H
        val availW = right - left
        val availH = bottom - top
        var w = availW
        var h = w / cardAspect
        if (h > availH) {
            h = availH
            w = h * cardAspect
        }
        val cardLeft = left + (availW - w) / 2f
        val cardTop = top + (availH - h) / 2f
        return RectF(cardLeft, cardTop, cardLeft + w, cardTop + h)
    }

    // -- asset lookup -------------------------------------------------------

    private fun assetBitmap(path: String): Bitmap? = runCatching {
        context.assets.open("visual/$path").use { BitmapFactory.decodeStream(it) }
    }.getOrNull()

    private fun frameBgAsset(rarity: Rarity): String = "cards/frame_bg/${rarity.name.lowercase()}.webp"

    private fun medallionAsset(rarity: Rarity): String = "cards/medallions/${rarity.name.lowercase()}.webp"

    private fun raritySymbolAsset(rarity: Rarity): String? = when (rarity) {
        Rarity.NORMAL -> "brand/rarity_symbols/rarity_normal.webp"
        Rarity.RARE -> "brand/rarity_symbols/rarity_rare.webp"
        Rarity.EPIC -> "brand/rarity_symbols/rarity_epic.webp"
        Rarity.LEGENDARY -> "brand/rarity_symbols/rarity_legendary.webp"
        Rarity.HIDDEN -> null
        Rarity.SPECIAL -> "brand/rarity_symbols/rarity_special.webp"
    }

    // backgrounds/share/<size>/bg_<rarity>_<square|vertical>.webp -- the
    // outer canvas backdrop, independent of the TCG card face itself.
    // HIDDEN's two visual families (CardStyle.isOpalHidden) map to the
    // pack's two HIDDEN backgrounds by tone: hidden_01 is the pale
    // iridescent/opal one, hidden_02 is the deep-navy starfield one.
    // v0.67: director flagged the app's install size -- these 14 files were
    // 1-2MB PNGs each (19MB total) despite being soft gradient/pattern
    // illustrations WebP compresses extremely well at high quality; verified
    // visually indistinguishable at quality=90 (see DEVELOPMENT_HISTORY.md
    // v0.67) before converting. BitmapFactory.decodeStream() (assetBitmap()
    // below) already decodes WebP natively, same as frameBgAsset()/
    // medallionAsset() above have relied on since before this file's own
    // v0.53 redesign -- no decoding logic changes needed here, only the
    // asset filename extensions.
    private fun backgroundSizeSuffix(format: Format): Pair<String, String> {
        val size = if (format == Format.STORY) "1080x1920" else "1080x1080"
        val suffix = if (format == Format.STORY) "vertical" else "square"
        return size to suffix
    }

    private fun backgroundAsset(rarity: Rarity, opal: Boolean, format: Format): String {
        val (size, suffix) = backgroundSizeSuffix(format)
        val rarityName = when (rarity) {
            Rarity.NORMAL -> "normal"
            Rarity.RARE -> "rare"
            Rarity.EPIC -> "epic"
            Rarity.LEGENDARY -> "legendary"
            Rarity.HIDDEN -> if (opal) "hidden_01" else "hidden_02"
            Rarity.SPECIAL -> "special"
        }
        return "backgrounds/share/$size/bg_${rarityName}_$suffix.webp"
    }

    private fun commonBackgroundAsset(format: Format): String {
        val (size, suffix) = backgroundSizeSuffix(format)
        return "backgrounds/share/$size/bg_common_$suffix.webp"
    }

    // Same incident -> illustration mapping the pre-redesign renderer used
    // (unrelated to the card-face visual redesign -- the art window just
    // needs *a* bitmap to cover-fit). v0.31/v0.32: per-rarity illustration
    // variants, all 12 types x 4 rarities have their own file.
    private val rarityIllustrationVariants: Set<String> = setOf(
        "QUICK_EXIT_NORMAL", "QUICK_EXIT_RARE", "QUICK_EXIT_EPIC", "QUICK_EXIT_LEGENDARY",
        "REENTRY_NORMAL", "REENTRY_RARE", "REENTRY_EPIC", "REENTRY_LEGENDARY",
        "REGULAR_NORMAL", "REGULAR_RARE", "REGULAR_EPIC", "REGULAR_LEGENDARY",
        "RETURN_TO_START_NORMAL", "RETURN_TO_START_RARE", "RETURN_TO_START_EPIC", "RETURN_TO_START_LEGENDARY",
        "PATROL_NORMAL", "PATROL_RARE", "PATROL_EPIC", "PATROL_LEGENDARY",
        "ESCAPE_FAILED_NORMAL", "ESCAPE_FAILED_RARE", "ESCAPE_FAILED_EPIC", "ESCAPE_FAILED_LEGENDARY",
        "FIRST_CONTACT_NORMAL", "FIRST_CONTACT_RARE", "FIRST_CONTACT_EPIC", "FIRST_CONTACT_LEGENDARY",
        "NIGHT_PATROL_NORMAL", "NIGHT_PATROL_RARE", "NIGHT_PATROL_EPIC", "NIGHT_PATROL_LEGENDARY",
        "APP_WANDERING_NORMAL", "APP_WANDERING_RARE", "APP_WANDERING_EPIC", "APP_WANDERING_LEGENDARY",
        "HUNDRED_VISITS_NORMAL", "HUNDRED_VISITS_RARE", "HUNDRED_VISITS_EPIC", "HUNDRED_VISITS_LEGENDARY",
        "DIGITAL_LOST_NORMAL", "DIGITAL_LOST_RARE", "DIGITAL_LOST_EPIC", "DIGITAL_LOST_LEGENDARY",
        "DAWN_SURVIVOR_NORMAL", "DAWN_SURVIVOR_RARE", "DAWN_SURVIVOR_EPIC", "DAWN_SURVIVOR_LEGENDARY",
    )

    private fun incidentIllustrationAsset(type: IncidentType, rarity: Rarity): String {
        val base = incidentIllustrationBase(type)
        val key = "${type.name}_${rarity.name}"
        return if (rarityIllustrationVariants.contains(key)) {
            val dot = base.lastIndexOf('.')
            base.substring(0, dot) + "_${rarity.name.lowercase()}" + base.substring(dot)
        } else {
            base
        }
    }

    private fun incidentIllustrationBase(type: IncidentType): String = when (type) {
        IncidentType.QUICK_EXIT -> "incidents/card_ready/incident_quick_exit.webp"
        IncidentType.REENTRY -> "incidents/card_ready/incident_reentry.webp"
        IncidentType.REGULAR -> "incidents/card_ready/incident_regular.webp"
        IncidentType.RETURN_TO_START -> "incidents/card_ready/incident_return_to_start.webp"
        IncidentType.PATROL -> "incidents/card_ready/incident_patrol.webp"
        IncidentType.ESCAPE_FAILED -> "incidents/card_ready/incident_escape_failed.webp"
        IncidentType.FIRST_CONTACT -> "incidents/card_ready/incident_first_contact.webp"
        IncidentType.NIGHT_PATROL -> "incidents/card_ready/incident_night_patrol.webp"
        IncidentType.APP_WANDERING -> "incidents/card_ready/incident_app_wandering.webp"
        IncidentType.HUNDRED_VISITS -> "incidents/card_ready/incident_hundred_visits.webp"
        IncidentType.DIGITAL_LOST -> "incidents/card_ready/incident_digital_lost.webp"
        IncidentType.DAWN_SURVIVOR -> "incidents/card_ready/incident_dawn_survivor.webp"
        IncidentType.HIDDEN_LOOP -> "incidents/card_ready/incident_hidden_loop.webp"
        IncidentType.HIDDEN_NIGHT_ACTIVITY -> "incidents/card_ready/incident_hidden_night_activity.webp"
        IncidentType.CHRISTMAS_SPECIAL -> "incidents/card_ready/incident_christmas_special.webp"
    }

    // -- generic bitmap helpers ---------------------------------------------

    /** Scales [bmp] to fully cover [dest] (may crop), centered. */
    private fun drawCover(canvas: Canvas, bmp: Bitmap, dest: RectF, paint: Paint) {
        val scale = maxOf(dest.width() / bmp.width, dest.height() / bmp.height)
        val dx = dest.left + (dest.width() - bmp.width * scale) / 2f
        val dy = dest.top + (dest.height() - bmp.height * scale) / 2f
        val matrix = Matrix().apply { setScale(scale, scale); postTranslate(dx, dy) }
        canvas.save()
        canvas.clipRect(dest)
        canvas.drawBitmap(bmp, matrix, paint)
        canvas.restore()
    }
}
