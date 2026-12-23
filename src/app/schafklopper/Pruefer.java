package app.schafklopper;

import java.io.ByteArrayInputStream;
import java.security.Signature;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;

/** Prueft, ob ein Update mit demselben Schluessel signiert ist wie die App. */
final class Pruefer {
    static boolean echt(byte[] daten, byte[] signatur, byte[] zertifikat) {
        try {
            Certificate c = CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(zertifikat));
            Signature s = Signature.getInstance("SHA256withRSA");
            s.initVerify(c.getPublicKey());
            s.update(daten);
            return s.verify(signatur);
        } catch (Exception e) {
            return false;
        }
    }
}
