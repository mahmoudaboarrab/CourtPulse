package com.courtpulse.app.util

/**
 * روابط صور تجريبية ثابتة — مستخدمة في MockPlayerData وفي Seeder حسابات الاختبار (debug).
 *
 * - صور الملاعب: صور حقيقية لملاعب كرة قدم وناس بتلعب، وملاعب بادل، من Wikimedia Commons (رخص حرة).
 *   اتأكدنا إنها بترجّع HTTP 200 مع User-Agent التطبيق.
 *   ملحوظة: Wikimedia بترفض (403) الـ User-Agent الافتراضي بتاع OkHttp، عشان كده RemoteImage بيبعت User-Agent خاص بيه.
 * - صور البروفايل: randomuser.me (HTTP 200).
 * - لو أي رابط فشل، RemoteImage بيعرض الـ fallback (Placeholder) بدل مساحة فاضية.
 *
 * الرخص (للاختبار فقط — قبل الـ Production استبدلها بصور الملاعب الحقيقية، أو اذكر المصدر لصور CC BY / CC BY-SA):
 *  Sports field, Olhos de Água (1)(2) — CC BY-SA 4.0
 *  DFC 5331 / DFC 5328 / DFC 5329, Klet Kaeo night matches — CC BY-SA 4.0
 *  Football Under Floodlights (geograph 619765) — CC BY-SA 2.0
 *  Football match at night from sideline — CC BY-SA 4.0
 *  Futebol Gaúcho — CC BY-SA 4.0
 *  Kolkata street football — CC BY 2.0
 *  Fußballspiel, Halle, Sportstrasse, Rácalmás — CC BY-SA 4.0
 *  Mecz piłkarski Wisła Kraków – Zagłębie Sosnowiec — CC BY 4.0
 *  Padel court / Padel Court in Nsambya / Padel court along Ggaba road — CC0
 */
object SampleImages {

    const val PLAYER_AVATAR = "https://randomuser.me/api/portraits/men/32.jpg"
    const val OWNER_AVATAR = "https://randomuser.me/api/portraits/men/75.jpg"

    private const val COMMONS = "https://thumb.wikimedia.org/wikipedia/commons/thumb"
    private const val COMMONS_ORIGINAL = "https://upload.wikimedia.org/wikipedia/commons"

    /** ملاعب كرة قدم وناس بتلعب كورة. */
    val FOOTBALL_PHOTOS: List<String> = listOf(
        "$COMMONS/f/f1/DFC_5331_A_late-night_match_at_Klet_Kaeo_a_player_in_red_sprints_toward_goal_as_defenders_close_in_under_the_floodlights.jpg/960px-DFC_5331_A_late-night_match_at_Klet_Kaeo_a_player_in_red_sprints_toward_goal_as_defenders_close_in_under_the_floodlights.jpg",
        "$COMMONS/8/8b/DFC_5329_Evening_kickabout_in_Klet_Kaeo_-_teammates_line_up_as_a_player_strikes_the_ball_on_the_artificial_turf.jpg/960px-DFC_5329_Evening_kickabout_in_Klet_Kaeo_-_teammates_line_up_as_a_player_strikes_the_ball_on_the_artificial_turf.jpg",
        "$COMMONS/f/f0/2017-08-04_Sports_field%2C_Caminho_Vale_da_Azinheira%2C_Olhos_de_%C3%81gua_%281%29.JPG/960px-2017-08-04_Sports_field%2C_Caminho_Vale_da_Azinheira%2C_Olhos_de_%C3%81gua_%281%29.JPG",
        "$COMMONS/b/b9/DFC_5328_Referee_signals_as_a_player_stands_over_the_ball_during_a_nighttime_amateur_football_match_at_Klet_Kaeo_Sattahip.jpg/960px-DFC_5328_Referee_signals_as_a_player_stands_over_the_ball_during_a_nighttime_amateur_football_match_at_Klet_Kaeo_Sattahip.jpg",
        "$COMMONS/4/41/Football_match_at_night_from_sideline.jpg/960px-Football_match_at_night_from_sideline.jpg",
        "$COMMONS/2/20/Fu%C3%9Fballspiel%2C_Halle%2C_Sportstrasse%2C_2026_R%C3%A1calm%C3%A1s.jpg/960px-Fu%C3%9Fballspiel%2C_Halle%2C_Sportstrasse%2C_2026_R%C3%A1calm%C3%A1s.jpg",
        "$COMMONS/b/b5/Kolkata_street_football.jpg/960px-Kolkata_street_football.jpg",
        "$COMMONS/a/af/2017-08-04_Sports_field%2C_Caminho_Vale_da_Azinheira%2C_Olhos_de_%C3%81gua_%282%29.JPG/960px-2017-08-04_Sports_field%2C_Caminho_Vale_da_Azinheira%2C_Olhos_de_%C3%81gua_%282%29.JPG",
        "$COMMONS_ORIGINAL/0/0f/Football_Under_Floodlights_-_geograph.org.uk_-_619765.jpg",
        "$COMMONS_ORIGINAL/c/c9/Futebol_Ga%C3%BAcho.jpg",
        "$COMMONS/5/5c/Mecz_pi%C5%82karski_Wis%C5%82a_Krak%C3%B3w_-_Zag%C5%82%C4%99bie_Sosnwoiec%2C_28_pa%C5%BAdziernika_2022%2C_Po%C5%BCegnanie_Stadionu_Ludowego%2C_KP.jpg/960px-Mecz_pi%C5%82karski_Wis%C5%82a_Krak%C3%B3w_-_Zag%C5%82%C4%99bie_Sosnwoiec%2C_28_pa%C5%BAdziernika_2022%2C_Po%C5%BCegnanie_Stadionu_Ludowego%2C_KP.jpg"
    )

    /** ملاعب بادل (CC0). */
    val PADEL_PHOTOS: List<String> = listOf(
        "$COMMONS/7/72/Padel_court.jpg/960px-Padel_court.jpg",
        "$COMMONS/1/16/Padel_Court_in_Nsambya.jpg/960px-Padel_Court_in_Nsambya.jpg",
        "$COMMONS/b/bf/Padel_court_along_Ggaba_road.jpg/960px-Padel_court_along_Ggaba_road.jpg"
    )

    /**
     * صور معرض الملعب: أول صورة هي الغلاف. ثابتة لنفس الـ slug (مش عشوائية)،
     * وكل ملعب بيبدأ من مكان مختلف في القايمة عشان الملاعب متتشابهش.
     * أي slug فيه "padel" بياخد صور بادل.
     */
    fun fieldPhotos(slug: String, count: Int): List<String> {
        val pool = if (slug.contains("padel", ignoreCase = true)) PADEL_PHOTOS else FOOTBALL_PHOTOS
        val start = Math.floorMod(slug.hashCode(), pool.size)
        return (0 until count.coerceIn(0, pool.size)).map { index -> pool[(start + index) % pool.size] }
    }
}
