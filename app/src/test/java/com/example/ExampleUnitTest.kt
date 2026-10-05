package com.example

import com.example.model.TransactionType
import com.example.parser.EthiopianSmsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun testCbeCreditMessageParsing() {
    val message = "Dear Mr Natnael your Account 1****2219 has been credited with ETB 5000.00. Your Current Balance is ETB 38763.77. Thank you for Banking with CBE! for Reciept https://apps.cbe.com.et:100/BranchReceipt/FT26269J7LC6&04012219"

    val result = EthiopianSmsParser.parse(message, "CBE")
    assertNotNull(result)
    assertEquals(TransactionType.CREDIT, result!!.transactionType)
    assertEquals(5000.00, result.amount, 0.01)
    assertEquals(38763.77, result.balanceAfter, 0.01)
    assertEquals("1****2219", result.accountNumber)
    assertEquals("FT26269J7LC6", result.receiptRef)
    assertTrue(result.receiptUrl!!.contains("BranchReceipt"))
  }

  @Test
  fun testCbeTransferMessageWithFeesParsing() {
    val message = "Dear  Natnael Workneh Beyene You have successfully transferred ETB50.00 from account 1**2219 to account 1**0779 (Selima Delil Mifta). Service charge of ETB 0.50 and VAT(15%) of ETB0.08 and Disaster Recovery(5%) of 0.03 with total of ETB50.61 .Your current balance is ETB5,105.58. Thanks for Banking with CBE. https://mbreciept.cbe.com.et/v2-hfHCxHaq8K6CNHe0vEjP  for feedback: https://forms.gle/kGNGQpG3mQCCk3iD6"

    val result = EthiopianSmsParser.parse(message, "CBE")
    assertNotNull(result)
    assertEquals(TransactionType.DEBIT, result!!.transactionType)
    assertEquals(50.00, result.amount, 0.01)
    assertEquals(0.50, result.serviceFee, 0.01)
    assertEquals(0.08, result.vatFee, 0.01)
    assertEquals(0.03, result.disasterRecoveryFee, 0.01)
    assertEquals(50.61, result.totalDeduction, 0.01)
    assertEquals(5105.58, result.balanceAfter, 0.01)
    assertEquals("Selima Delil Mifta", result.recipientName)
    assertEquals("1**0779", result.recipientAccount)
    assertEquals("https://mbreciept.cbe.com.et/v2-hfHCxHaq8K6CNHe0vEjP", result.receiptUrl)
  }

  @Test
  fun testCbeSecondTransferMessageParsing() {
    val message = "Dear  Natnael Workneh Beyene You have successfully transferred ETB1250.00 from account 1**2219 to account 1**1458 (Addis Alemu Kerga). Service charge of ETB 1.00 and VAT(15%) of ETB0.15 and Disaster Recovery(5%) of 0.05 with total of ETB1251.20 .Your current balance is ETB3,854.38. Thanks for Banking with CBE. https://mbreciept.cbe.com.et/v2-hfHCxHasLpj7YBWkbkIg  for feedback: https://forms.gle/kGNGQpG3mQCCk3iD6"

    val result = EthiopianSmsParser.parse(message, "CBE")
    assertNotNull(result)
    assertEquals(TransactionType.DEBIT, result!!.transactionType)
    assertEquals(1250.00, result.amount, 0.01)
    assertEquals(1.00, result.serviceFee, 0.01)
    assertEquals(0.15, result.vatFee, 0.01)
    assertEquals(0.05, result.disasterRecoveryFee, 0.01)
    assertEquals(1251.20, result.totalDeduction, 0.01)
    assertEquals(3854.38, result.balanceAfter, 0.01)
    assertEquals("Addis Alemu Kerga", result.recipientName)
  }

  @Test
  fun testCbeDebitTransactionMessageParsing() {
    val message = "Dear Natnael Workneh Beyene A debit transaction of ETB 20.0. has occurred on your account 1****2219. Service charge of ETB 0.00 and VAT(15%) of 0.0 and Disaster Recovery(5%) of 0.00 with total of ETB20.00 .Your current balance is ETB6,004.55. Thanks for Banking with CBE. https://mbreciept.cbe.com.et/v2-hfHCxHlU2rZ4HO9glwxp  for feedback: https://forms.gle/kGNGQpG3mQCCk3iD6"

    val result = EthiopianSmsParser.parse(message, "CBE")
    assertNotNull(result)
    assertEquals(TransactionType.DEBIT, result!!.transactionType)
    assertEquals(20.0, result.amount, 0.01)
    assertEquals(0.00, result.serviceFee, 0.01)
    assertEquals(0.00, result.vatFee, 0.01)
    assertEquals(0.00, result.disasterRecoveryFee, 0.01)
    assertEquals(20.00, result.totalDeduction, 0.01)
    assertEquals(6004.55, result.balanceAfter, 0.01)
    assertEquals("1****2219", result.accountNumber)
    assertEquals("Natnael Workneh Beyene", result.senderName)
    assertEquals("https://mbreciept.cbe.com.et/v2-hfHCxHlU2rZ4HO9glwxp", result.receiptUrl)
    assertEquals("v2-hfHCxHlU2rZ4HO9glwxp", result.receiptRef)
  }

  @Test
  fun testCbeReceivedIncomingPaymentWithSenderName() {
    val message = "Dear Natnael Workneh Beyene You have received ETB 9,000.00 from account 1**7527 (Biruk H/gebireal W/tsadik) to your account 1**2219. Your current balance is ETB33,763.77. Thanks for Banking with CBE. https://mbreciept.cbe.com.et/v2-hfHCxHbi3aE3MEYdCby7  for feedback: https://forms.gle/kGNGQpG3mQCCk3iD6"

    val result = EthiopianSmsParser.parse(message, "CBE")
    assertNotNull(result)
    assertEquals(TransactionType.CREDIT, result!!.transactionType)
    assertEquals(9000.00, result.amount, 0.01)
    assertEquals(33763.77, result.balanceAfter, 0.01)
    assertEquals("1**2219", result.accountNumber)
    assertEquals("1**7527", result.recipientAccount)
    assertEquals("Biruk H/gebireal W/tsadik", result.senderName)
    assertEquals("Biruk H/gebireal W/tsadik", result.recipientName)
    assertEquals("https://mbreciept.cbe.com.et/v2-hfHCxHbi3aE3MEYdCby7", result.receiptUrl)
    assertEquals("v2-hfHCxHbi3aE3MEYdCby7", result.receiptRef)
  }

  @Test
  fun testCbeSecondReceivedIncomingPaymentWithSenderName() {
    val message = "Dear Natnael Workneh Beyene You have received ETB 6,000.00 from account 1**4649 (Robel Engida Birhane) to your account 1**2219. Your current balance is ETB24,763.77. Thanks for Banking with CBE. https://mbreciept.cbe.com.et/v2-hfHCxHbq4SoQBx4TrwgB  for feedback: https://forms.gle/kGNGQpG3mQCCk3iD6"

    val result = EthiopianSmsParser.parse(message, "CBE")
    assertNotNull(result)
    assertEquals(TransactionType.CREDIT, result!!.transactionType)
    assertEquals(6000.00, result.amount, 0.01)
    assertEquals(24763.77, result.balanceAfter, 0.01)
    assertEquals("1**2219", result.accountNumber)
    assertEquals("1**4649", result.recipientAccount)
    assertEquals("Robel Engida Birhane", result.senderName)
    assertEquals("Robel Engida Birhane", result.recipientName)
  }

  @Test
  fun testCbeDebitedForWaterAndSewerageAuthority() {
    val message = "Dear Mr Natnael your Account 1****2219 has been debited for A.A. WATER  SEWARAGE AUTHORIT with ETB 396.15. Your Current Balance is ETB 5608.4. Thank you for Banking with CBE!. For feedback https://shorturl.at/auUX0 for Reciept https://apps.cbe.com.et:100/BranchReceipt/FT26273PRF2G&04012219"

    val result = EthiopianSmsParser.parse(message, "CBE")
    assertNotNull(result)
    assertEquals(TransactionType.DEBIT, result!!.transactionType)
    assertEquals(396.15, result.amount, 0.01)
    assertEquals(5608.4, result.balanceAfter, 0.01)
    assertEquals("1****2219", result.accountNumber)
    assertEquals("Addis Ababa Water & Sewerage Authority", result.recipientName)
    assertEquals("BILLS_UTILITIES", result.category)
    assertEquals("https://apps.cbe.com.et:100/BranchReceipt/FT26273PRF2G&04012219", result.receiptUrl)
    assertEquals("FT26273PRF2G", result.receiptRef)
  }
}

