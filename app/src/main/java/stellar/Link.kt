package stellar

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import javax.net.ssl.*
import javax.security.auth.x500.X500Principal

const val SECURE_PORT=18443

// The PC learns this installation's public certificate through authorized USB.
class TabletIdentity {
 private val alias="stellar-link-v1"
 private val keys=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
 init {
  if(!keys.containsAlias(alias)){
   val generator=KeyPairGenerator.getInstance("EC","AndroidKeyStore")
   generator.initialize(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY)
    .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
    .setCertificateSubject(X500Principal("CN=stellar-tablet"))
    .setDigests(KeyProperties.DIGEST_SHA256,KeyProperties.DIGEST_SHA384,KeyProperties.DIGEST_SHA512)
    .build())
   generator.generateKeyPair()
  }
 }
 val certificate:String=Base64.getEncoder().encodeToString(keys.getCertificate(alias).encoded)
 val sockets:SSLServerSocketFactory=SSLContext.getInstance("TLS").apply{
  val km=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
  km.init(keys,null)
  init(km.keyManagers,null,null)
 }.serverSocketFactory
}
