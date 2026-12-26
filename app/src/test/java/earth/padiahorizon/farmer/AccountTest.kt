package earth.padiahorizon.farmer
import org.junit.Assert.*
import org.junit.Test
class AccountTest {
    @Test fun mails() { listOf("a@b.in", "first.last@mail.co.uk").forEach { assertTrue(it, Account.isMail(it)) }; listOf("", "a", "a@b", "a b@c.in", "@c.in", "a@.in", "a@b.", "9876543210").forEach { assertFalse(it, Account.isMail(it)) }; assertEquals("a@b.in", Account.clean(" A@B.in ")) }
}
