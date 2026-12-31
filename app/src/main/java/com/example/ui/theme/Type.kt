package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppFontOption

val PlusJakartaSansFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val OutfitFamily = FontFamily(Font(R.font.outfit, FontWeight.Normal))
val InterFamily = FontFamily(Font(R.font.inter, FontWeight.Normal))
val SpaceGroteskFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
val DmSansFamily = FontFamily(Font(R.font.dm_sans, FontWeight.Normal))
val ManropeFamily = FontFamily(Font(R.font.manrope, FontWeight.Normal))
val RedHatDisplayFamily = FontFamily(Font(R.font.red_hat_display, FontWeight.Normal))
val RubikFamily = FontFamily(Font(R.font.rubik, FontWeight.Normal))
val WorkSansFamily = FontFamily(Font(R.font.work_sans, FontWeight.Normal))
val IbmPlexSansFamily = FontFamily(Font(R.font.ibm_plex_sans, FontWeight.Normal))
val MontserratFamily = FontFamily(Font(R.font.montserrat, FontWeight.Normal))
val NunitoFamily = FontFamily(Font(R.font.nunito, FontWeight.Normal))
val QuicksandFamily = FontFamily(Font(R.font.quicksand, FontWeight.Normal))
val RalewayFamily = FontFamily(Font(R.font.raleway, FontWeight.Normal))
val BricolageGrotesqueFamily = FontFamily(Font(R.font.bricolage_grotesque, FontWeight.Normal))
val FrauncesFamily = FontFamily(Font(R.font.fraunces, FontWeight.Normal))
val PlayfairDisplayFamily = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))
val SpaceMonoFamily = FontFamily(Font(R.font.space_mono, FontWeight.Normal))
val JetBrainsMonoFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
val SoraFamily = FontFamily(Font(R.font.sora, FontWeight.Normal))

fun fontFamilyFor(option: AppFontOption): FontFamily = when (option) {
    AppFontOption.GOOGLE_SANS_FLEX -> SoraFamily // Closest expressive adaptive geometric sans bundled locally
    AppFontOption.SYSTEM_DEFAULT -> FontFamily.Default
    AppFontOption.INTER -> InterFamily
    AppFontOption.PLUS_JAKARTA_SANS -> PlusJakartaSansFamily
    AppFontOption.DM_SANS -> DmSansFamily
    AppFontOption.MANROPE -> ManropeFamily
    AppFontOption.OUTFIT -> OutfitFamily
    AppFontOption.SPACE_GROTESK -> SpaceGroteskFamily
    AppFontOption.RED_HAT_DISPLAY -> RedHatDisplayFamily
    AppFontOption.RUBIK -> RubikFamily
    AppFontOption.WORK_SANS -> WorkSansFamily
    AppFontOption.IBM_PLEX_SANS -> IbmPlexSansFamily
    AppFontOption.MONTSERRAT -> MontserratFamily
    AppFontOption.NUNITO -> NunitoFamily
    AppFontOption.QUICKSAND -> QuicksandFamily
    AppFontOption.RALAWAY -> RalewayFamily
    AppFontOption.BRICOLAGE_GROTESQUE -> BricolageGrotesqueFamily
    AppFontOption.FRAUNCES -> FrauncesFamily
    AppFontOption.PLAYFAIR_DISPLAY -> PlayfairDisplayFamily
    AppFontOption.SPACE_MONO -> SpaceMonoFamily
}

fun buildSkyWaveTypography(option: AppFontOption): Typography {
    val family = fontFamilyFor(option)
    return Typography(
        displaySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            letterSpacing = (-0.5).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            letterSpacing = (-0.3).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 26.sp
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 24.sp
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 21.sp
        ),
        titleSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 16.sp
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            lineHeight = 12.sp
        )
    )
}

val Typography = buildSkyWaveTypography(AppFontOption.PLUS_JAKARTA_SANS)
