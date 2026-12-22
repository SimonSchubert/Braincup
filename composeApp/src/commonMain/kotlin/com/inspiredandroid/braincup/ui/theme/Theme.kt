package com.inspiredandroid.braincup.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import braincup.composeapp.generated.resources.Res
import braincup.composeapp.generated.resources.bungee
import braincup.composeapp.generated.resources.rubik_bold
import braincup.composeapp.generated.resources.rubik_medium
import braincup.composeapp.generated.resources.rubik_regular
import braincup.composeapp.generated.resources.rubik_semibold
import braincup.composeapp.generated.resources.tektur
import org.jetbrains.compose.resources.Font
import androidx.compose.ui.text.intl.Locale as ComposeLocale

val Primary = Color(0xFFED7354)

/**
 * Heading chip colour for the main-menu sections that are not a [GameCategory] — the untimed
 * games, Learn and Sponsors.
 *
 * A warm neutral rather than a fifth hue, so the four skill colours stay the only coloured
 * headings, and fixed across themes like the category accents are: taking the theme's own
 * `surfaceVariant` here made a muddy dark block of it in the dark theme.
 */
val MenuSectionAccent = Color(0xFFF0EAE2)

/**
 * Tile accents for the two main-menu sections that are not a [GameCategory].
 *
 * Their own hues rather than borrowed ones: every tile in these sections used to wear whichever
 * accent its game happened to carry, so the untimed row was Logic's lavender three times, two
 * browns and Perception's peach, and a Learn topic was indistinguishable from a Math mini game.
 * Rose and cyan are gaps left by the four skill colours (mint, lavender, peach, blue), so a
 * section still reads as one thing without colliding with any of them. Learn is the cool one on
 * purpose: its glyphs are drawn in the primary orange, and on the amber this started as they went
 * warm on warm.
 */
val UntimedSectionAccent = Color(0xFFFCE7F3)
val LearnSectionAccent = Color(0xFFCFFAFE)
private val OnPrimary = Color.White
private val Secondary = Color(0xFFC45C44)
private val OnSecondary = Color.White
private val Background = Color.White
private val OnBackground = Color.Black
private val Surface = Color.White
private val OnSurface = Color.Black
private val SurfaceVariant = Color(0xFFF5F5F5)
private val OnSurfaceVariant = Color(0xFF666666)

val SuccessGreen = Color(0xFF5C8E58)
val ErrorRed = Color(0xFFB00020)

/**
 * The second teaching colour in the Learn section: the working, as opposed to the numbers the
 * question gives you.
 *
 * Blue rather than a second warm tone, and blue rather than green, for two reasons. Green now
 * means one thing only - a correct answer - so a figure that used it to mean "the other group"
 * was saying "correct" about numbers nobody had answered yet. And orange against blue is the one
 * accent pair that stays distinct under every kind of colour blindness, which matters in a section
 * whose figures carry their meaning in colour.
 *
 * The exact tone is picked for its worst case rather than its best: 4.09:1 on the light panel a
 * figure is drawn on, 3.74:1 on warm dark and 4.71:1 on OLED. That is a better floor than either
 * colour it sits beside - [SuccessGreen] bottoms out at 3.52 and [Primary] at 2.68, on the light
 * panel - so the working never becomes the hardest thing on the screen to read.
 */
val WorkingBlue = Color(0xFF4478C2)

/**
 * The third teaching colour in the Learn section: a third group, where a figure has one.
 *
 * Only a handful of figures cut their subject into more than two runs - a 3 : 2 : 1 ratio bar is the
 * shape that needs it - and until this existed they wrapped back round to [Primary], so the third
 * run and the first were painted the same colour and the picture said they were the same thing.
 *
 * Not green, deliberately. [SuccessGreen] means "correct" everywhere in the section, and a group
 * nobody has answered anything about is not correct; that is the same reason the working is blue
 * rather than green. So the third group is a plum, which is the one remaining hue with room between
 * it and both accents.
 *
 * Measured on the `surfaceVariant` panel a figure is actually drawn on, in each of the three
 * schemes: **3.65:1 light `#F5F5F5`, 3.73:1 warm dark `#2E2622`, 4.55:1 OLED `#161616`**. That floor
 * of 3.65 is the highest in the teaching palette - [WorkingBlue] bottoms out at 3.33 on the same
 * panels, [SuccessGreen] at 3.52 and [Primary] at 2.68.
 *
 * Worth being straight about the colour blindness, because the orange-against-blue claim does not
 * extend to a third hue for free: simulated as a dichromat would see it, this sits 25 CIELAB units
 * from [WorkingBlue] at its worst (protanopia) and further from everything else. That is comfortably
 * the *best*-separated colour in the palette rather than a weak link - the existing orange against
 * [SuccessGreen] is 9 units under protanopia - but it is separation by lightness and saturation
 * rather than by hue, which is all a dichromat has left once the red-green and blue-yellow axes are
 * spent. The figures that use it back the colour up: the runs are adjacent, sized differently, and
 * each one is numbered above and below.
 */
val GroupPlum = Color(0xFFB0679E)

// ErrorRed is a light-theme red: on the near-black dark/OLED backgrounds it only reaches 2.3:1,
// so error text ("delete", "stuck", wrong-answer marks) is barely legible. The dark schemes use a
// lighter red instead, which clears 5.6:1 on warm dark and 6.6:1 on OLED. Boards that stay light
// in every theme (Nurikabe, Shikaku, Cat Queens) keep [ErrorRed] directly, since their surface
// does not follow the scheme.
val ErrorRedOnDark = Color(0xFFFF5252)
val OnErrorRedOnDark = Color(0xFF410002)

// Start CTA on the instructions screen. A cool teal that contrasts the warm orange brand and is
// never used by demo tiles, so the real "Start" action never blends into the orange animation.
// Brand-pinned (constant across light/dark/OLED) and dark enough for white bold text to read.
val StartAccent = Color(0xFF14857A)

// Brand-pinned container tones — used by banners and game-state visuals that should
// stay consistent regardless of Material You dynamic color. Values match M3 light defaults.
val PrimaryContainer = Color(0xFFEADDFF)
val OnPrimaryContainer = Color(0xFF21005D)

/**
 * The Learn section's answer states, brand-pinned for the same reason [PrimaryContainer] is.
 *
 * On Android 12+ an unset theme resolves through `dynamicDarkColorScheme`, so a tile left on
 * `colorScheme.error` is painted whatever the wallpaper suggests. Measured on a stock wallpaper
 * that landed on `#F2B8B5`, which carries white text at 1.71:1 - the state a learner who is
 * struggling sees most often was the least legible thing in the section.
 *
 * Both faces are picked to clear 4.5:1 against white ink *and* 3:1 against the darkest background
 * the app ships (OLED black and the warm dark `#1B1614`), which is a narrower band than it sounds:
 * darken a face for the text and it starts to sink into the background behind it.
 *
 * [LearnCorrectFace] is [SuccessGreen] taken down one step. The ink colour of an answer stays
 * [SuccessGreen] exactly - that is the green the figure marks its value in and the green a solved
 * formula resolves `{c:}` to - and this is only the face a filled tile is painted with.
 */
val LearnCorrectFace = Color(0xFF4F7A4B)
val LearnWrongFace = Color(0xFFC62828)

/**
 * The review card for a question that was missed: pale, so it is the loudest card in the list.
 *
 * A review list exists to be read for the ones that went wrong, so the miss is the card that gets
 * called out. Values are the M3 light error-container pair, pinned the same way.
 */
val LearnWrongContainer = Color(0xFFF9DEDC)
val OnLearnWrongContainer = Color(0xFF410E0B)

/** [SuccessGreen] darkened until it reads on the pale [PrimaryContainer] a feedback card uses. */
val SuccessGreenOnContainer = Color(0xFF3B5C38)

// Pre-baked alpha variants of brand colors that recur across screens.
val SuccessGreenSoft = Color(0xFF5C8E58).copy(alpha = 0.15f)
val OnPrimaryContainerSubtle = OnPrimaryContainer.copy(alpha = 0.15f)
val OnPrimaryContainerDisabled = OnPrimaryContainer.copy(alpha = 0.12f)

/**
 * The card that says a certificate has been earned, in the medal's own colour family.
 *
 * Left on `secondaryContainer` it resolved to the same grey as a lesson that had not been started,
 * so the one celebratory thing on a sub-topic's screen was also its dullest card.
 */
val MedalContainer = Color(0xFFFFF1C2)
val OnMedalContainer = Color(0xFF4A3A00)

val MedalGold = Color(0xFFFFD700)
val MedalSilver = Color(0xFFC0C0C0)
val MedalBronze = Color(0xFFCD7F32)

val LightsOutOnColor = Color(0xFFFFC107)
val LightsOutOffColor = Color(0xFF424242)

// Off cells are drawn sunken (isSelected = !on), and PrismTile repaints a sunken face with its
// side tone = face.darken(0.7f). On the dark schemes 0x42 sinks to 0x2E, which all but vanishes
// against a near-black background; 0x8A sinks to 0x61 and still reads as unmistakably "off"
// next to the amber on-color.
val LightsOutOffColorDark = Color(0xFF8A8A8A)

/** Vibrant pastel zone colors for Cat Queens, by region id (Knot uses up to nine pairs). The board
 *  also draws bold region borders, so the puzzle stays solvable when hues are hard to tell apart. */
val CatRegionColors = listOf(
    Color(0xFF6EC6E6), // sky blue
    Color(0xFFB39DDB), // lavender
    Color(0xFFFFD54F), // sunflower
    Color(0xFFE57399), // rose
    Color(0xFF4DB6AC), // teal
    Color(0xFFAED581), // leaf green
    Color(0xFFFFB074), // peach
    Color(0xFFF48FB1), // blossom pink
    Color(0xFFA1887F), // mocha, so Knot's nine-pair levels never repeat a colour
)

// Wordle tile feedback. The three classic hues, kept constant across light/dark/OLED so the
// green/yellow/gray meaning never shifts; white text reads on all three. Empty/pending tiles use
// theme surface tones instead so they recede.
val WordleCorrect = Color(0xFF6AAA64)
val WordlePresent = Color(0xFFC9B458)
val WordleAbsent = Color(0xFF787C7E)

// The colour-blind setting swaps to the high-contrast Wordle pair: orange and light blue stay apart
// under every kind of colour blindness and differ in lightness too. Light blue is too pale for
// white letters, so it takes dark ones.
val WordleCorrectAccessible = Color(0xFFF5793A)
val WordlePresentAccessible = Color(0xFF85C0F9)
val WordlePresentAccessibleText = Color(0xFF1B1B1B)

// Color Confusion cell faces. Tuned so toggle state stays unambiguous under bright-sunlight glare
// without the bright selected face looking harsh in normal viewing conditions. In dark mode the
// unselected face is also lifted off the very dark surface tone for the same reason; light mode
// keeps the theme's surfaceContainer since it's already bright enough.
val SelectedTileFaceLight = Color(0xFF6E6E6E)
val SelectedTileFaceDark = Color(0xFFA8A8A8)
val UnselectedTileFaceDark = Color(0xFF454545)

val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    secondary = Secondary,
    onSecondary = OnSecondary,
    background = Background,
    onBackground = OnBackground,
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurfaceVariant,
    error = ErrorRed,
    onError = Color.White,
)

// Warm dark: near-black tones biased toward the orange brand instead of neutral gray, so the
// dark theme feels warm rather than clinical. OLED below keeps the pure-black variant.
// surfaceContainerHighest is set explicitly: left to the M3 baseline it resolves to a cool blue-gray
// (#36343B) that clashes with these warm tones, and it carries disabled controls (the Bulls & Cows
// keypad, Wordle's pending tiles), so its ink pairing has to be predictable.
// surfaceContainer is the face of nearly every tile and card in the games, and a prism draws its
// sides darker than its face: it has to sit far enough above the background that those sides are
// still visible, or a board of tiles flattens into one dark sheet.
val DarkColorScheme = darkColorScheme(
    primary = Primary,
    onPrimary = Color.White,
    secondary = Primary,
    onSecondary = Color.White,
    background = Color(0xFF1B1614),
    onBackground = Color(0xFFE6E1E5),
    surface = Color(0xFF1B1614),
    onSurface = Color(0xFFE6E1E5),
    surfaceVariant = Color(0xFF2E2622),
    onSurfaceVariant = Color(0xFFB0A8A2),
    surfaceContainer = Color(0xFF382E29),
    surfaceContainerHigh = Color(0xFF40352F),
    surfaceContainerHighest = Color(0xFF483C35),
    error = ErrorRedOnDark,
    onError = OnErrorRedOnDark,
)

// OLED: pure black background to save power on OLED panels. Container tones are lifted off pure
// black so the PrismTile bevel (which darkens the face color for its sides) stays visible on cards.
val OledColorScheme = darkColorScheme(
    primary = Primary,
    onPrimary = Color.White,
    secondary = Primary,
    onSecondary = Color.White,
    background = Color.Black,
    onBackground = Color(0xFFE6E1E5),
    surface = Color.Black,
    onSurface = Color(0xFFE6E1E5),
    surfaceVariant = Color(0xFF161616),
    onSurfaceVariant = Color(0xFFB0B0B0),
    surfaceContainer = Color(0xFF262626),
    surfaceContainerHigh = Color(0xFF2E2E2E),
    surfaceContainerHighest = Color(0xFF363636),
    error = ErrorRedOnDark,
    onError = OnErrorRedOnDark,
)

/**
 * True when the resolved app scheme is dark. Reads the live scheme rather than the OS setting, so
 * an explicit DARK/OLED pick is honoured and Material You dynamic color is covered too; ThemeMode
 * itself is not visible below App.kt. Every scheme the app resolves to sits far from the midpoint
 * (OLED 0.0, dark ~0.01, light 1.0).
 */
val isDarkColorScheme: Boolean
    @Composable
    @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.background.luminance() < 0.5f

// Locales whose scripts Bungee cannot render. Bungee only partially covers Greek (just
// μ, π, Δ, Ω) which produces a jarring mix, and has no Cyrillic/CJK/Thai/Arabic/Indic
// glyphs at all. These locales use Tektur instead (full Greek + Cyrillic, a heavy blocky
// look close to Bungee); Latin locales keep the Bungee brand, which covers their accents.
// Arabic, Persian, Urdu, Hebrew and the Indic scripts have no glyphs in either font and fall
// back to the system face, so they share Tektur to keep those locales visually consistent.
private val nonLatinDisplayLanguages =
    setOf(
        "el", "bg", "ru", "sr", "uk", "ja", "ko", "zh", "th", "hi", "bn", "ar", "fa", "ur", "he", "iw",
        "ta", "te", "mr", "gu", "kn", "ml", "pa",
    )

/**
 * The brand display face every [appTypography] style is built on.
 *
 * Public because text drawn straight onto a Canvas has no [MaterialTheme] typography to inherit
 * from and has to name its face itself.
 */
@Composable
fun displayFontFamily(): FontFamily = LocalDisplayFontFamily.current ?: rememberDisplayFontFamily()

@Composable
private fun rememberDisplayFontFamily(): FontFamily {
    val font = if (ComposeLocale.current.language in nonLatinDisplayLanguages) {
        Font(Res.font.tektur)
    } else {
        Font(Res.font.bungee)
    }
    return remember(font) { FontFamily(font) }
}

private fun appTypography(display: FontFamily): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.W100,
        fontSize = 57.sp,
        lineHeight = 64.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.W100,
        fontSize = 45.sp,
        lineHeight = 52.sp,
    ),
    displaySmall = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.W500,
        fontSize = 36.sp,
        lineHeight = 44.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.W700,
        fontSize = 32.sp,
        lineHeight = 40.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.W700,
        fontSize = 28.sp,
        lineHeight = 36.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.W700,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.W700,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.W500,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.W500,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.W700,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.W200,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.W500,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.W800,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.W500,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = display,
        fontWeight = FontWeight.W500,
        fontSize = 11.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun BraincupTheme(
    colorScheme: ColorScheme = if (isSystemInDarkTheme()) DarkColorScheme else LightColorScheme,
    content: @Composable () -> Unit,
) {
    val displayFont = rememberDisplayFontFamily()
    val numberFont = rememberNumberFontFamily()
    // Rebuilt only when the display face changes (i.e. the locale switches script). Left
    // unmemoized this allocated sixteen TextStyles and a Typography on every recomposition of the
    // app root, which is every navigation.
    val typography = remember(displayFont) { appTypography(displayFont) }
    CompositionLocalProvider(
        LocalDisplayFontFamily provides displayFont,
        LocalNumberFontFamily provides numberFont,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = PrismShapes,
            content = content,
        )
    }
}

/**
 * The two brand faces, resolved once by [BraincupTheme] instead of per caller.
 *
 * [numberFontFamily] has 60-odd call sites, a good few of them inside per-cell loops and
 * composables that recompose on a timer, and each call built a fresh [FontFamily] out of four
 * [Font] lookups. Null means "no theme above me": previews and any other caller outside
 * [BraincupTheme] fall back to building the family themselves, exactly as before.
 */
private val LocalDisplayFontFamily = staticCompositionLocalOf<FontFamily?> { null }
private val LocalNumberFontFamily = staticCompositionLocalOf<FontFamily?> { null }

/**
 * Rubik: a geometric sans used for number-heavy gameplay content (math problems, grids,
 * scores, timers). Far more legible than the Bungee display font while still fitting the
 * playful look. Bundles the weights the number widgets use so existing FontWeight values
 * resolve correctly.
 */
@Composable
fun numberFontFamily(): FontFamily = LocalNumberFontFamily.current ?: rememberNumberFontFamily()

@Composable
private fun rememberNumberFontFamily(): FontFamily {
    val regular = Font(Res.font.rubik_regular, FontWeight.W400)
    val medium = Font(Res.font.rubik_medium, FontWeight.W500)
    val semibold = Font(Res.font.rubik_semibold, FontWeight.W600)
    val bold = Font(Res.font.rubik_bold, FontWeight.W700)
    return remember(regular, medium, semibold, bold) {
        FontFamily(regular, medium, semibold, bold)
    }
}

/** Swap a theme TextStyle's font to the readable number font for gameplay numbers. */
@Composable
fun TextStyle.numeric(): TextStyle = copy(fontFamily = numberFontFamily())

/**
 * Same swap for long-form prose. Bungee is an all-caps display face, so paragraphs of it (license
 * texts) lose their capitalization and become a wall of shouting.
 */
@Composable
fun TextStyle.readable(): TextStyle = numeric()

/**
 * Render only the digit runs of [text] in the readable number font, leaving words and other
 * characters in the surrounding (Bungee) style. Use for mixed label+number strings like
 * "Level 4" or "Score: 12" so the word stays on-brand while the number is legible.
 *
 * Only ASCII digits 0-9 (with internal grouping/decimal separators) are restyled, since that is
 * the range the number font ships; localized non-Latin numerals fall through to the base style.
 */
@Composable
fun annotateNumbers(text: String): AnnotatedString {
    val family = numberFontFamily()
    return buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            if (text[i] in '0'..'9') {
                val start = i
                while (i < text.length &&
                    (
                        text[i] in '0'..'9' ||
                            ((text[i] == '.' || text[i] == ',') && i + 1 < text.length && text[i + 1] in '0'..'9')
                        )
                ) {
                    i++
                }
                withStyle(SpanStyle(fontFamily = family)) {
                    append(text.substring(start, i))
                }
            } else {
                append(text[i])
                i++
            }
        }
    }
}
