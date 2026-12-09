package com.courtpulse.app.util

/**
 * روابط صور تجريبية ثابتة — مستخدمة في MockPlayerData وفي Seeder حسابات الاختبار (debug).
 * - picsum.photos/seed/... بيرجّع نفس الصورة دايمًا لنفس الـ seed (اتأكدنا إنه بيرجّع HTTP 200).
 * - randomuser.me لصور البروفايل (HTTP 200).
 * - loremflickr.com مش مستخدم لأنه بيرجّع HTTP 500.
 * لو أي رابط فشل، RemoteImage بيعرض الـ fallback (Placeholder) بدل مساحة فاضية.
 */
object SampleImages {

    const val PLAYER_AVATAR = "https://randomuser.me/api/portraits/men/32.jpg"
    const val OWNER_AVATAR = "https://randomuser.me/api/portraits/men/75.jpg"

    fun fieldPhotos(slug: String, count: Int): List<String> =
        (1..count).map { index -> "https://picsum.photos/seed/courtpulse-$slug-$index/800/500" }
}
