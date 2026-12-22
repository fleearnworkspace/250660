package com.example

import com.example.core.payments.autopay.AutoPayMethod
import com.example.core.payments.autopay.AutoPaySmsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AutoPaySmsParserTest {

    @Test
    fun parsesBkashMoneyReceivedExactFormat() {
        val sms = "You have received Tk 500.00 from 01712345678. Ref ... Fee Tk 0.00. Balance Tk 1,500.00. TrxID 9KD7A1B2C3 at 22/12/2026 10:15"
        val parsed = AutoPaySmsParser.parse("bKash", sms, 1766376900000L)
        assertNotNull(parsed)
        assertEquals(AutoPayMethod.BKASH, parsed!!.method)
        assertEquals(500.0, parsed.amountBdt, 0.001)
        assertEquals("01712345678", parsed.senderMobile)
        assertEquals("9KD7A1B2C3", parsed.trxId)
    }

    @Test
    fun parsesBkashShortCodeAndCashIn() {
        val sms = "Cash In Tk 1,250.50 from 01812345678 successful. Fee Tk 0.00. Balance Tk 3,000.50. TrxID AB12CD34EF at 22/12/2026 11:00"
        val parsed = AutoPaySmsParser.parse("16247", sms, 1766379600000L)
        assertNotNull(parsed)
        assertEquals(AutoPayMethod.BKASH, parsed!!.method)
        assertEquals(1250.50, parsed.amountBdt, 0.001)
        assertEquals("01812345678", parsed.senderMobile)
        assertEquals("AB12CD34EF", parsed.trxId)
    }

    @Test
    fun parsesNagadVerticalFormatIgnoringRefAndBalance() {
        val sms = """
            Money Received.
            Amount: Tk 263.00
            Sender: 01889935205
            Ref: 1
            TxnID: 76C2ZQ0M
            Balance: Tk 266.43
        """.trimIndent()
        val parsed = AutoPaySmsParser.parse("NAGAD", sms, 1766380000000L)
        assertNotNull(parsed)
        assertEquals(AutoPayMethod.NAGAD, parsed!!.method)
        assertEquals(263.0, parsed.amountBdt, 0.001)
        assertEquals("01889935205", parsed.senderMobile)
        assertEquals("76C2ZQ0M", parsed.trxId)
    }

    @Test
    fun parsesNagadCashInWithUddoktaSender() {
        val sms = """
            Cash In Received.
            Amount: Tk 1,000.00
            Uddokta: 01911223344
            TxnID: 88AB99CD
            Balance: Tk 2,500.00
        """.trimIndent()
        val parsed = AutoPaySmsParser.parse("16167", sms, 1766380500000L)
        assertNotNull(parsed)
        assertEquals(AutoPayMethod.NAGAD, parsed!!.method)
        assertEquals(1000.0, parsed.amountBdt, 0.001)
        assertEquals("01911223344", parsed.senderMobile)
        assertEquals("88AB99CD", parsed.trxId)
    }

    @Test
    fun parsesUpayReceivedAcrossIdVariants() {
        val sms1 = "You have received Tk 350.00 from 01612345678. Balance Tk 950.00. TrxID UP99887766"
        val p1 = AutoPaySmsParser.parse("upay", sms1)
        assertNotNull(p1)
        assertEquals(AutoPayMethod.UPAY, p1!!.method)
        assertEquals(350.0, p1.amountBdt, 0.001)
        assertEquals("01612345678", p1.senderMobile)
        assertEquals("UP99887766", p1.trxId)

        val sms2 = "Money received BDT 750.50 from +8801711223344. Transaction ID: UPY123456. Balance BDT 1,200.50"
        val p2 = AutoPaySmsParser.parse("16268", sms2)
        assertNotNull(p2)
        assertEquals(AutoPayMethod.UPAY, p2!!.method)
        assertEquals(750.50, p2.amountBdt, 0.001)
        assertEquals("01711223344", p2.senderMobile)
        assertEquals("UPY123456", p2.trxId)
    }

    @Test
    fun parsesRocketFrom16216AndDbbl() {
        val sms = "Tk 400.00 received from A/C 017123456789. Fee Tk 0.00. Balance Tk 900.00. TxnId 4455667788"
        val p1 = AutoPaySmsParser.parse("16216", sms)
        assertNotNull(p1)
        assertEquals(AutoPayMethod.ROCKET, p1!!.method)
        assertEquals(400.0, p1.amountBdt, 0.001)
        assertEquals("017123456789", p1.senderMobile)
        assertEquals("4455667788", p1.trxId)

        val p2 = AutoPaySmsParser.parse("DBBL", sms)
        assertNotNull(p2)
        assertEquals(AutoPayMethod.ROCKET, p2!!.method)
    }

    @Test
    fun ignoresWrongSendersOtpsPromosAndOutgoingSms() {
        // Unknown sender
        assertNull(
            AutoPaySmsParser.parse(
                "01700000000",
                "You have received Tk 500.00 from 01712345678. TrxID 9KD7A1B2C3"
            )
        )
        // OTP / verification code
        assertNull(
            AutoPaySmsParser.parse(
                "bKash",
                "Your bKash verification code is 123456. Never share your OTP with anyone. You have received Tk 500.00 TrxID 9KD7A1B2C3"
            )
        )
        // Promo message
        assertNull(
            AutoPaySmsParser.parse(
                "NAGAD",
                "Congratulations! Win Tk 10,000 cashback promo today! TxnID PROMO123"
            )
        )
        // Outgoing Send Money
        assertNull(
            AutoPaySmsParser.parse(
                "bKash",
                "You have sent Tk 500.00 to 01712345678. Fee Tk 5.00. Balance Tk 1,000.00. TrxID 9KD7A1B2C3"
            )
        )
        // Cash Out
        assertNull(
            AutoPaySmsParser.parse(
                "bKash",
                "Cash Out Tk 1,000.00 to 01712345678 successful. Fee Tk 18.50. Balance Tk 500.00. TrxID 9KD7A1B2C4"
            )
        )
        // Mobile Recharge
        assertNull(
            AutoPaySmsParser.parse(
                "Nagad",
                "Mobile Recharge of Tk 50.00 to 01712345678 successful. TxnID RCH12345"
            )
        )
    }
}
