package com.example.model

import androidx.compose.ui.graphics.Color

enum class EthiopianBank(
  val id: String,
  val displayName: String,
  val shortName: String,
  val primaryColor: Color,
  val secondaryColor: Color,
  val senderKeywords: List<String>,
  val description: String,
  val sampleAccountNumber: String
) {
  CBE(
    id = "cbe",
    displayName = "Commercial Bank of Ethiopia",
    shortName = "CBE",
    primaryColor = Color(0xFF68297A),
    secondaryColor = Color(0xFFD4AF37),
    senderKeywords = listOf("cbe", "cbetest", "889", "commercialbankofethiopia", "cbe.com.et"),
    description = "Ethiopia's largest state-owned commercial bank",
    sampleAccountNumber = "1****2219"
  ),
  TELEBIRR(
    id = "telebirr",
    displayName = "telebirr (Ethio Telecom)",
    shortName = "Telebirr",
    primaryColor = Color(0xFF005BAB),
    secondaryColor = Color(0xFF00A3E0),
    senderKeywords = listOf("telebirr", "127", "ethiotelecom"),
    description = "Mobile money service powered by Ethio Telecom",
    sampleAccountNumber = "0911****88"
  ),
  AWASH(
    id = "awash",
    displayName = "Awash Bank",
    shortName = "Awash",
    primaryColor = Color(0xFF004B87),
    secondaryColor = Color(0xFFFDB913),
    senderKeywords = listOf("awash", "awashbank", "awash-bank", "8980"),
    description = "First private commercial bank in Ethiopia",
    sampleAccountNumber = "0132****49"
  ),
  ENAT(
    id = "enat",
    displayName = "Enat Bank",
    shortName = "Enat",
    primaryColor = Color(0xFFF58220),
    secondaryColor = Color(0xFF006A4E),
    senderKeywords = listOf("enat", "enatbank", "enat bank"),
    description = "Private bank with a focus on women's banking",
    sampleAccountNumber = "0721****3001"
  ),
  NIB(
    id = "nib",
    displayName = "Nib International Bank",
    shortName = "NIB",
    primaryColor = Color(0xFFF7941D),
    secondaryColor = Color(0xFF1B3A6B),
    senderKeywords = listOf("nib", "nibbank", "nibbanksc", "9698"),
    description = "Private commercial bank (Nib International Bank)",
    sampleAccountNumber = "****5137"
  ),
  BOA(
    id = "boa",
    displayName = "Bank of Abyssinia",
    shortName = "Abyssinia",
    primaryColor = Color(0xFFC78B00),
    secondaryColor = Color(0xFF1E3A8A),
    senderKeywords = listOf("abyssinia", "boa", "abyssiniabank"),
    description = "Leading private bank with Apollo digital banking",
    sampleAccountNumber = "1098****32"
  ),
  MPESA(
    id = "mpesa",
    displayName = "M-PESA (Safaricom)",
    shortName = "M-Pesa",
    primaryColor = Color(0xFFE60000),
    secondaryColor = Color(0xFF00853F),
    senderKeywords = listOf("mpesa", "m-pesa", "safaricom"),
    description = "Global mobile money operator in Ethiopia",
    sampleAccountNumber = "0770****12"
  ),
  DASHEN(
    id = "dashen",
    displayName = "Dashen Bank (Amole)",
    shortName = "Dashen",
    primaryColor = Color(0xFF104E8B),
    secondaryColor = Color(0xFFE65100),
    senderKeywords = listOf("dashen", "dashenbank", "amole"),
    description = "Pioneer in card and digital payment channels",
    sampleAccountNumber = "5100****77"
  ),
  COOP(
    id = "coop",
    displayName = "Cooperative Bank of Oromia",
    shortName = "Coop",
    primaryColor = Color(0xFF7B1113),
    secondaryColor = Color(0xFFEAA822),
    senderKeywords = listOf("coop", "coopbank", "cooperativebank"),
    description = "Major retail & cooperative banking institution",
    sampleAccountNumber = "1000****90"
  );

  companion object {
    fun fromId(id: String): EthiopianBank = entries.find { it.id.equals(id, ignoreCase = true) } ?: CBE

    /**
     * Short keywords (<= 3 chars: "cbe", "127", "889", "boa", "nib") only count on an EXACT match,
     * otherwise they hit random text such as an amount "1,889.00" or the word "boat".
     * Longer keywords match anywhere in the sender / message.
     */
    fun matchesSender(senderOrContent: String): EthiopianBank? {
      val lower = senderOrContent.trim().lowercase()
      return entries.find { bank ->
        bank.senderKeywords.any { keyword ->
          if (keyword.length <= 3) lower == keyword else lower.contains(keyword)
        }
      }
    }
  }
}