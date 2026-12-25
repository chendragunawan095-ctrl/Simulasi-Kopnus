package com.example.domain

typealias InsuranceTableMap = Map<PensionType, Map<String, Map<Int, Double>>>

object DefaultInsuranceTables {

    val AGE_GROUPS: List<AgeGroup> = listOf(
        AgeGroup(index = "0", minAge = 0, maxAge = 60, label = "s/d 60 tahun"),
        AgeGroup(index = "1", minAge = 61, maxAge = 65, label = "61–65 tahun"),
        AgeGroup(index = "2", minAge = 66, maxAge = 70, label = "66–70 tahun"),
        AgeGroup(index = "3", minAge = 71, maxAge = 74, label = "71–74 tahun"),
        AgeGroup(index = "4", minAge = 75, maxAge = 79, label = "75–79 tahun"),
        AgeGroup(index = "5", minAge = 80, maxAge = 83, label = "Platinum Plus 80–83 tahun")
    )

    val DEFAULT_TABLES: InsuranceTableMap = mapOf(
        PensionType.SENDIRI to mapOf(
            "0" to linkedMapOf(
                12 to 0.703, 24 to 1.357, 36 to 2.01, 48 to 2.664, 60 to 3.302,
                72 to 3.956, 84 to 4.609, 96 to 5.262, 108 to 5.916, 120 to 6.569,
                132 to 7.223, 144 to 7.876, 156 to 8.529, 168 to 9.168, 180 to 9.821,
                192 to 12.29, 204 to 12.73, 216 to 13.17, 228 to 13.61, 240 to 14.05
            ),
            "1" to linkedMapOf(
                12 to 1.795, 24 to 2.54, 36 to 3.285, 48 to 4.045, 60 to 4.79,
                72 to 6.035, 84 to 6.78, 96 to 7.525, 108 to 8.27, 120 to 9.03,
                132 to 9.775, 144 to 10.52, 156 to 10.765, 168 to 11.51, 180 to 12.01,
                192 to 13.75, 204 to 14.25, 216 to 14.75, 228 to 15.25
            ),
            "2" to linkedMapOf(
                12 to 1.973, 24 to 2.914, 36 to 3.837, 48 to 4.761, 60 to 5.701,
                72 to 6.925, 84 to 7.848, 96 to 8.789, 108 to 9.712, 120 to 12.62,
                132 to 13.282, 144 to 13.944, 156 to 14.356, 168 to 15.018
            ),
            "3" to linkedMapOf(
                12 to 6.353, 24 to 12.495, 36 to 18.743, 48 to 23.741, 60 to 29.677,
                72 to 30.825, 84 to 31.795, 96 to 32.792, 108 to 33.789
            ),
            "4" to linkedMapOf(
                12 to 8.473, 24 to 15.945, 36 to 21.418, 48 to 24.14, 60 to 30.175
            ),
            "5" to linkedMapOf(
                12 to 23.0, 24 to 23.0, 36 to 28.25, 48 to 33.5, 60 to 33.5
            )
        ),
        PensionType.JANDA to mapOf(
            "0" to linkedMapOf(
                12 to 1.153, 24 to 2.166, 36 to 3.179, 48 to 4.177, 60 to 5.161,
                72 to 6.144, 84 to 7.128, 96 to 8.111, 108 to 9.094, 120 to 10.048,
                132 to 11.002, 144 to 11.955, 156 to 12.909, 168 to 13.833, 180 to 14.756
            ),
            "1" to linkedMapOf(
                12 to 2.246, 24 to 3.352, 36 to 4.459, 48 to 5.565, 60 to 6.656,
                72 to 8.233, 84 to 9.309, 96 to 10.385, 108 to 11.462, 120 to 12.523,
                132 to 13.57, 144 to 14.616, 156 to 15.163, 168 to 16.194, 180 to 16.694
            ),
            "2" to linkedMapOf(
                12 to 2.486, 24 to 3.837, 36 to 5.171, 48 to 6.488, 60 to 7.822,
                72 to 9.421, 84 to 10.721, 96 to 12.038, 108 to 13.337, 120 to 13.949,
                132 to 14.611, 144 to 15.273, 156 to 15.685, 168 to 16.347
            ),
            "3" to linkedMapOf(
                12 to 7.387, 24 to 14.197, 36 to 20.449, 48 to 24.94, 60 to 30.892,
                72 to 31.902, 84 to 32.372, 96 to 33.369, 108 to 34.366
            ),
            "4" to linkedMapOf(
                12 to 8.5, 24 to 15.994, 36 to 21.488, 48 to 25.359, 60 to 31.416
            ),
            "5" to linkedMapOf(
                12 to 23.353, 24 to 23.353, 36 to 28.692, 48 to 34.43, 60 to 34.43
            )
        ),
        PensionType.DUDA to mapOf(
            "0" to linkedMapOf(
                12 to 1.153, 24 to 2.166, 36 to 3.179, 48 to 4.177, 60 to 5.161,
                72 to 6.144, 84 to 7.128, 96 to 8.111, 108 to 9.094, 120 to 10.048
            ),
            "1" to linkedMapOf(
                12 to 2.246, 24 to 3.352, 36 to 4.459, 48 to 5.565, 60 to 6.656,
                72 to 8.233, 84 to 9.309, 96 to 10.385, 108 to 11.462, 120 to 12.523
            ),
            "2" to linkedMapOf(
                12 to 2.486, 24 to 3.837, 36 to 5.171, 48 to 6.488, 60 to 7.822,
                72 to 9.421, 84 to 10.721, 96 to 12.038, 108 to 13.337, 120 to 13.949
            ),
            "3" to linkedMapOf(
                12 to 7.387, 24 to 14.197, 36 to 20.449, 48 to 24.94, 60 to 30.892,
                72 to 31.902, 84 to 32.372, 96 to 33.369, 108 to 34.366
            ),
            "4" to linkedMapOf(
                12 to 8.5, 24 to 15.994, 36 to 21.488, 48 to 25.359, 60 to 31.416
            ),
            "5" to linkedMapOf(
                12 to 23.353, 24 to 23.353, 36 to 28.692, 48 to 34.43, 60 to 34.43
            )
        )
    )
}
