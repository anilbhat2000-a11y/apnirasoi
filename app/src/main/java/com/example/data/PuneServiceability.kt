package com.example.data

/**
 * Single source of truth for Pune-only delivery serviceability across ApniRasoi.
 * Restricts customer orders and saved delivery addresses to Pune & Pimpri-Chinchwad (PCMC)
 * and returns the exact user-facing error message for any out-of-Pune location.
 */
object PuneServiceability {

    const val OUT_OF_PUNE_MESSAGE = "We do not have services available in this location"
    const val PUNE_ONLY_BADGE = "PUNE ONLY"
    const val PUNE_ZONE_HINT = "Orders are currently accepted for Pune & Pimpri-Chinchwad only (PIN 411xxx / 412xxx)."

    private val sixDigitPinRegex = Regex("""\b(\d{6})\b""")

    private val nonPuneCityTokens = listOf(
        "mumbai", "bombay", "navi mumbai", "thane", "kalyan", "dombivli", "vasai", "virar", "panvel",
        "indore", "bhopal", "ujjain", "gwalior", "jabalpur",
        "delhi", "new delhi", "noida", "greater noida", "gurgaon", "gurugram", "faridabad", "ghaziabad",
        "bengaluru", "bangalore", "mysuru", "mysore", "mangalore", "mangaluru", "hubli",
        "hyderabad", "secunderabad", "visakhapatnam", "vizag", "vijayawada",
        "chennai", "madras", "coimbatore", "madurai",
        "kolkata", "calcutta", "howrah", "siliguri",
        "jaipur", "udaipur", "jodhpur", "kota", "ajmer",
        "ahmedabad", "surat", "vadodara", "baroda", "rajkot", "gandhinagar",
        "nagpur", "nashik", "nasik", "aurangabad", "chhatrapati sambhajinagar", "solapur",
        "kolhapur", "satara", "sangli", "ratnagiri", "jalgaon", "ahmednagar", "amravati", "nanded", "latur",
        "goa", "panaji", "margao",
        "lucknow", "kanpur", "varanasi", "agra", "prayagraj", "allahabad", "meerut",
        "chandigarh", "mohali", "panchkula", "amritsar", "ludhiana", "jalandhar",
        "kochi", "cochin", "thiruvananthapuram", "trivandrum", "kozhikode",
        "patna", "ranchi", "bhubaneswar", "cuttack", "guwahati", "dehradun", "shimla", "srinagar", "jammu"
    )

    private val puneAreaTokens = listOf(
        "pune", "poona", "pimpri", "chinchwad", "pcmc",
        "kothrud", "baner", "balewadi", "wakad", "hinjewadi", "hinjawadi",
        "koregaon park", "koregaon", "viman nagar", "vimannagar", "kalyani nagar", "kalyaninagar",
        "aundh", "shivajinagar", "shivaji nagar", "deccan", "deccan gymkhana",
        "hadapsar", "magarpatta", "kharadi", "bavdhan", "pashan", "sus",
        "katraj", "bibwewadi", "bibvewadi", "kondhwa", "undri", "wagholi",
        "nigdi", "akurdi", "bhosari", "ravet", "warje", "karve nagar", "karvenagar",
        "yerwada", "yerawada", "swargate", "fc road", "jm road", "fergusson college",
        "senapati bapat", "sadashiv peth", "narayan peth", "shaniwar peth",
        "kasba peth", "budhwar peth", "raviwar peth", "somwar peth", "mangalwar peth",
        "khadki", "kirkee", "lohegaon", "dhanori", "chakan", "talegaon",
        "mundhwa", "wanowrie", "wanwadi", "nibm", "pisoli", "dhayari", "sinhagad",
        "keshav nagar", "tathawade", "punawale", "moshi", "charholi",
        "sangvi", "pimple saudagar", "pimple nilakh", "pimple gurav", "rahatani",
        "dapodi", "bopodi", "erandwane", "model colony", "prabhat road",
        "law college road", "bhandarkar road", "boat club road", "bund garden",
        "vishrantwadi", "tingre nagar", "manjri", "phursungi", "ambegaon",
        "narhe", "vadgaon", "wadgaon", "alandi", "dehu", "saswad", "lonavala", "baramati", "shirur"
    )

    /**
     * Checks whether a 6-digit Indian PIN code belongs to Pune / Pimpri-Chinchwad / Pune district.
     * Pune city & PCMC use 411001–411062 (411xxx); Pune district uses 412001–412399.
     */
    fun isValidPunePincode(pincode: String): Boolean {
        val digits = pincode.filter { it.isDigit() }
        if (digits.length != 6) return false
        val code = digits.toIntOrNull() ?: return false
        return code in 411000..411999 || code in 412000..412399
    }

    /**
     * Returns true ONLY if the supplied delivery location is in Pune / Pimpri-Chinchwad.
     */
    fun isServiceableInPune(
        address: String,
        city: String = "",
        pincode: String = ""
    ): Boolean {
        val cleanAddress = address.trim()
        val cleanCity = city.trim()
        val explicitPin = pincode.filter { it.isDigit() }
        val embeddedPins = sixDigitPinRegex.findAll(cleanAddress).map { it.groupValues[1] }.toList()

        // 1. If a 6-digit PIN is provided (either in pincode field or embedded in address), it must be a Pune PIN.
        if (explicitPin.length == 6 && !isValidPunePincode(explicitPin)) {
            return false
        }
        if (embeddedPins.isNotEmpty() && embeddedPins.any { !isValidPunePincode(it) }) {
            return false
        }

        // 2. Reject explicit non-Pune cities even if mixed with ambiguous text.
        val combinedLower = "$cleanCity $cleanAddress".lowercase()
        if (containsAnyWholeToken(combinedLower, nonPuneCityTokens)) {
            return false
        }

        // 3. If a non-empty city field is explicitly provided, it must refer to Pune / PCMC / a Pune locality.
        if (cleanCity.isNotBlank()) {
            val cityLower = cleanCity.lowercase()
            val cityIsPune = containsAnyWholeToken(cityLower, puneAreaTokens)
            if (!cityIsPune) return false
        }

        // 4. Valid Pune PIN (explicit or embedded) confirms serviceability.
        if (explicitPin.length == 6 && isValidPunePincode(explicitPin)) {
            return true
        }
        if (embeddedPins.any { isValidPunePincode(it) }) {
            return true
        }

        // 5. Fallback when no 6-digit PIN was provided yet: require explicit Pune / PCMC / Pune locality mention.
        return containsAnyWholeToken(combinedLower, puneAreaTokens)
    }

    /**
     * Returns null when the location is serviceable in Pune, or [OUT_OF_PUNE_MESSAGE] otherwise.
     */
    fun validateDeliveryLocation(
        address: String,
        city: String = "",
        pincode: String = ""
    ): String? {
        return if (isServiceableInPune(address = address, city = city, pincode = pincode)) {
            null
        } else {
            OUT_OF_PUNE_MESSAGE
        }
    }

    /**
     * Quick check for whether a saved address is inside the Pune service area.
     */
    fun isSavedAddressServiceable(saved: CustomerDeliveryAddress): Boolean {
        return isServiceableInPune(
            address = saved.formattedFullAddress,
            city = saved.city,
            pincode = saved.pincode
        )
    }

    /**
     * Rough GPS bounding box for Pune Metropolitan Region (Pune + PCMC + suburbs).
     */
    fun isWithinPuneGeofence(lat: Double, lng: Double): Boolean {
        return lat in 18.25..18.90 && lng in 73.55..74.20
    }

    private fun containsAnyWholeToken(text: String, tokens: List<String>): Boolean {
        if (text.isBlank()) return false
        return tokens.any { token ->
            val escaped = Regex.escape(token)
            Regex("""(?<![a-z0-9])$escaped(?![a-z0-9])""").containsMatchIn(text)
        }
    }
}
