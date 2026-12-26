package earth.padiahorizon.farmer

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Accounts of the Padia app. Until the server exists they live on this phone. The password itself is never kept, only a scrambled form. */
object Account {
    private val mail = Regex("[^@\\s]+@[^@\\s.]+(\\.[^@\\s.]+)+")
    fun isMail(s: String) = mail.matches(s)
    fun clean(s: String) = s.trim().lowercase(java.util.Locale.ROOT)
    fun salt(): String = Base64.encodeToString(ByteArray(16).also { SecureRandom().nextBytes(it) }, Base64.NO_WRAP)
    fun scramble(password: String, salt: String): String = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(PBEKeySpec(password.toCharArray(), Base64.decode(salt, Base64.NO_WRAP), 120_000, 256)).encoded.let { Base64.encodeToString(it, Base64.NO_WRAP) }
    fun right(password: String, salt: String, kept: String) = MessageDigest.isEqual(scramble(password, salt).toByteArray(), kept.toByteArray())
}
