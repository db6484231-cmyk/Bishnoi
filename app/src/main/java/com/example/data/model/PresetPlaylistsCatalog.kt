package com.example.data.model

data class PresetSongSpec(
    val title: String,
    val artistDisplay: String,
    val primaryQuery: String,
    val fallbackQuery: String,
    val languageHint: String,
)

data class PresetPlaylistSpec(
    val name: String,
    val description: String,
    val songs: List<PresetSongSpec>,
)

object PresetPlaylistsCatalog {

    val all: List<PresetPlaylistSpec> = listOf(
        PresetPlaylistSpec(
            name = "Playlist 1",
            description = "Punjabi & Haryanvi Anthems • 22 tracks",
            songs = listOf(
                PresetSongSpec("Thaat", "Babbar, Refix", "Thaat Babbar", "Thaat Refix", "Punjabi"),
                PresetSongSpec("The Beast", "Cheema Y, Gur Sidhu", "The Beast Cheema Y", "The Beast Gur Sidhu", "Punjabi"),
                PresetSongSpec("80 Lakh", "D Naveen, Shiva Choudhary", "80 Lakh D Naveen", "80 Lakh Shiva Choudhary", "Haryanvi"),
                PresetSongSpec("Tough", "Krish Rao", "Tough Krish Rao", "Krish Rao Tough", "Haryanvi"),
                PresetSongSpec("Legacy", "Vikram Sarkar, Billa Sonipat", "Legacy Vikram Sarkar", "Legacy Billa Sonipat", "Haryanvi"),
                PresetSongSpec("EX-FILES", "Baggh-e SMG, BIG KAY S", "EX-FILES Baggh-e SMG", "Ex Files SMG", "Punjabi"),
                PresetSongSpec("Low Fade", "Karan Aujla, Mxrci", "Low Fade Karan Aujla", "Low Fade Mxrci", "Punjabi"),
                PresetSongSpec("UNFOLD", "CHANNA", "Unfold Channa", "UNFOLD CHANNA", "Punjabi"),
                PresetSongSpec("Nightout", "ARSHAD VTR, TARUN VTR", "Nightout Arshad VTR", "Nightout Tarun VTR", "Punjabi"),
                PresetSongSpec("FORMULA", "Hammy Muzic, Syphr", "Formula Hammy Muzic", "Formula Syphr", "Punjabi"),
                PresetSongSpec("2 Bhai", "Mohit Ladhotiya, Bhadak Singh", "2 Bhai Mohit Ladhotiya", "Do Bhai Mohit Ladhotiya", "Haryanvi"),
                PresetSongSpec("Jaguar", "Sukh-E Muzical Doctorz", "Jaguar Sukh-E", "Jaguar Muzical Doctorz", "Punjabi"),
                PresetSongSpec("Brotherhood", "Rav Aulakh", "Brotherhood Rav Aulakh", "Rav Aulakh Brotherhood", "Punjabi"),
                PresetSongSpec("GODFATHER", "Sukha, Prodgk", "Godfather Sukha", "Godfather Prodgk", "Punjabi"),
                PresetSongSpec("Warning", "ADDI KALYAN", "Warning Addi Kalyan", "Addi Kalyan Warning", "Haryanvi"),
                PresetSongSpec("Knife Brows", "Dhanda Nyoliwala", "Knife Brows Dhanda Nyoliwala", "Knife Brows", "Haryanvi"),
                PresetSongSpec("Zigane", "Dhanda Nyoliwala, Shevv", "Zigane Dhanda Nyoliwala", "Zigane Shevv", "Haryanvi"),
                PresetSongSpec("On The Way", "Khasa Aala Chahar, KD Desirock", "On The Way Khasa Aala Chahar", "On The Way KD", "Haryanvi"),
                PresetSongSpec("Filam", "Duryodhan Rana, Jaiveer Thakran", "Filam Duryodhan Rana", "Filam Jaiveer", "Haryanvi"),
                PresetSongSpec("Rutba", "The LeKhak", "Rutba The Lekhak", "Rutba Lekhak", "Haryanvi"),
                PresetSongSpec("Yamraaj", "The LeKhak, BAD Junkie", "Yamraaj The Lekhak", "Yamraaj Bad Junkie", "Haryanvi"),
                PresetSongSpec("No Time", "Vikram Sarkar", "No Time Vikram Sarkar", "Vikram Sarkar No Time", "Haryanvi"),
            ),
        ),
        PresetPlaylistSpec(
            name = "Playlist 2",
            description = "Dhanda Nyoliwala, Karan Aujla, Shubh, Sidhu & AP Dhillon • 23 tracks",
            songs = listOf(
                PresetSongSpec("Russian Bandana", "Dhanda Nyoliwala", "Russian Bandana Dhanda Nyoliwala", "Russian Bandana", "Haryanvi"),
                PresetSongSpec("Not Guilty", "Dhanda Nyoliwala", "Not Guilty Dhanda Nyoliwala", "Not Guilty", "Haryanvi"),
                PresetSongSpec("Tension", "Dhanda Nyoliwala", "Tension Dhanda Nyoliwala", "Dhanda Nyoliwala Tension", "Haryanvi"),
                PresetSongSpec("Wavy", "Karan Aujla, Jay Trak", "Wavy Karan Aujla", "Karan Aujla Wavy", "Punjabi"),
                PresetSongSpec("Winning Speech", "Karan Aujla, Mxrci", "Winning Speech Karan Aujla", "Winning Speech", "Punjabi"),
                PresetSongSpec("Supreme", "Shubh", "Supreme Shubh", "Shubh Supreme", "Punjabi"),
                PresetSongSpec("Cheques", "Shubh", "Cheques Shubh", "Shubh Cheques", "Punjabi"),
                PresetSongSpec("Still Rollin", "Shubh", "Still Rollin Shubh", "Still Rollin", "Punjabi"),
                PresetSongSpec("Bandana", "Shubh", "Bandana Shubh", "Shubh Bandana", "Punjabi"),
                PresetSongSpec("Elevated", "Shubh", "Elevated Shubh", "Shubh Elevated", "Punjabi"),
                PresetSongSpec("East Side Flow", "Sidhu Moose Wala", "East Side Flow Sidhu Moose Wala", "East Side Flow", "Punjabi"),
                PresetSongSpec("Old Money", "AP Dhillon", "Old Money AP Dhillon", "AP Dhillon Old Money", "Punjabi"),
                PresetSongSpec("STFU", "AP Dhillon, Shinda Kahlon", "STFU AP Dhillon", "STFU Shinda Kahlon", "Punjabi"),
                PresetSongSpec("Insane", "AP Dhillon, Shinda Kahlon, Gurinder Gill", "Insane AP Dhillon", "Insane Shinda Kahlon", "Punjabi"),
                PresetSongSpec("Same Beef", "Bohemia, Sidhu Moose Wala", "Same Beef Sidhu Moose Wala", "Same Beef Bohemia", "Punjabi"),
                PresetSongSpec("Levels", "Sidhu Moose Wala, Sunny Malton", "Levels Sidhu Moose Wala", "Levels Sunny Malton", "Punjabi"),
                PresetSongSpec("Zigane", "Dhanda Nyoliwala, Shevv", "Zigane Dhanda Nyoliwala", "Zigane", "Haryanvi"),
                PresetSongSpec("Boom Shaka", "KR\$NA, Dhanda Nyoliwala", "Boom Shaka Dhanda Nyoliwala", "Boom Shaka KRSNA", "Haryanvi"),
                PresetSongSpec("Lalkara", "Diljit Dosanjh, Intense, Sultaan", "Lalkara Diljit Dosanjh", "Lalkara", "Punjabi"),
                PresetSongSpec("The Beast", "Cheema Y, Gur Sidhu", "The Beast Cheema Y", "The Beast Gur Sidhu", "Punjabi"),
                PresetSongSpec("Brown Munde", "AP Dhillon, Gminxr, Gurinder Gill", "Brown Munde AP Dhillon", "Brown Munde", "Punjabi"),
                PresetSongSpec("Ashke", "Karan Aujla", "Ashke Karan Aujla", "Karan Aujla Ashke", "Punjabi"),
                PresetSongSpec("Straight Up", "Karan Aujla", "Straight Up Karan Aujla", "Karan Aujla Straight Up", "Punjabi"),
            ),
        ),
        PresetPlaylistSpec(
            name = "Playlist 3",
            description = "Masoom Sharma & Amit Saini Rohtakiya Haryanvi Hits • 21 tracks",
            songs = listOf(
                PresetSongSpec("Takkar", "Masoom Sharma, Ashu Twinkle", "Takkar Masoom Sharma", "Takkar Ashu Twinkle", "Haryanvi"),
                PresetSongSpec("Raat Ke Shikari", "Masoom Sharma, Sweta Chauhan", "Raat Ke Shikari Masoom Sharma", "Raat Ke Shikari", "Haryanvi"),
                PresetSongSpec("Chambal K Dakku", "Masoom Sharma, Rahul Muana", "Chambal K Dakku Masoom Sharma", "Chambal Ke Daku Masoom Sharma", "Haryanvi"),
                PresetSongSpec("Warning", "Masoom Sharma, Swara Verma", "Warning Masoom Sharma", "Warning Masoom Sharma Swara", "Haryanvi"),
                PresetSongSpec("Arbi Ghode", "Masoom Sharma, Jaivir Rathee", "Arbi Ghode Masoom Sharma", "Arbi Ghode", "Haryanvi"),
                PresetSongSpec("Kaali Gaadi", "Amit Saini Rohtakiya", "Kaali Gaadi Amit Saini Rohtakiya", "Kali Gadi Amit Saini", "Haryanvi"),
                PresetSongSpec("Lofar", "Masoom Sharma, Swara Verma", "Lofar Masoom Sharma", "Loafer Masoom Sharma", "Haryanvi"),
                PresetSongSpec("Ramayan Ka Saar", "Masoom Sharma", "Ramayan Ka Saar Masoom Sharma", "Ramayan Ka Saar", "Haryanvi"),
                PresetSongSpec("4 5 Pistol", "Masoom Sharma, Swara Verma", "4 5 Pistol Masoom Sharma", "Pistol Masoom Sharma", "Haryanvi"),
                PresetSongSpec("Dhara 302", "Amit Saini Rohtakiya", "Dhara 302 Amit Saini Rohtakiya", "Dhara 302 Amit Saini", "Haryanvi"),
                PresetSongSpec("Rohtak 3", "Amit Saini Rohtakiya", "Rohtak 3 Amit Saini Rohtakiya", "Rohtak 3 Amit Saini", "Haryanvi"),
                PresetSongSpec("Khokhe", "Amit Saini Rohtakiya", "Khokhe Amit Saini Rohtakiya", "Khokhe Amit Saini", "Haryanvi"),
                PresetSongSpec("Yaha Ke Bahubali", "Masoom Sharma, Pinna Music", "Yaha Ke Bahubali Masoom Sharma", "Bahubali Masoom Sharma", "Haryanvi"),
                PresetSongSpec("12 Bande", "Masoom Sharma, Bintu Pabra", "12 Bande Masoom Sharma", "12 Bande Bintu Pabra", "Haryanvi"),
                PresetSongSpec("Ghode 3", "Masoom Sharma, Girik Aman", "Ghode 3 Masoom Sharma", "Ghode 3", "Haryanvi"),
                PresetSongSpec("PITTAL", "PS Polist", "Pittal PS Polist", "Pittal Haryanvi", "Haryanvi"),
                PresetSongSpec("Yaari", "Masoom Sharma, Rohit Lamba", "Yaari Masoom Sharma", "Yaari Masoom Sharma Rohit Lamba", "Haryanvi"),
                PresetSongSpec("Shikari", "Masoom Sharma, Ashu Twinkle", "Shikari Masoom Sharma", "Shikari Ashu Twinkle", "Haryanvi"),
                PresetSongSpec("2 Ghode", "Masoom Sharma, Kp Kundu", "2 Ghode Masoom Sharma", "Do Ghode Masoom Sharma", "Haryanvi"),
                PresetSongSpec("Kalam Tod Di", "Masoom Sharma, Khushi Verma", "Kalam Tod Di Masoom Sharma", "Kalam Tod Di", "Haryanvi"),
                PresetSongSpec("Bau Ji", "Mohit Ladhotiya", "Bau Ji Mohit Ladhotiya", "Bauji Mohit Ladhotiya", "Haryanvi"),
            ),
        ),
    )

    fun findByName(name: String): PresetPlaylistSpec? =
        all.firstOrNull { it.name.equals(name, ignoreCase = true) }
}
