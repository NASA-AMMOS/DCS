package gov.nasa.jpl.ammos.kmc.crypto.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;

import javax.crypto.AEADBadTagException;

import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

import gov.nasa.jpl.ammos.kmc.crypto.KmcCryptoException;
import gov.nasa.jpl.ammos.kmc.crypto.KmcCryptoException.KmcCryptoErrorCode;
import gov.nasa.jpl.ammos.kmc.crypto.model.Status;

// The mapping itself is tested in kmc-crypto (KmcCryptoFailuresTest); these tests check the service's status.
public class CryptoServiceUtilitiesTest {

    private static final Gson gson = new Gson();

    @Test
    public void errorCodeAndRootCauseAreIncluded() {
        // same shape as DecrypterLibrary reporting a GCM tag mismatch
        AEADBadTagException root = new AEADBadTagException("Tag mismatch");
        IOException io = new IOException("javax.crypto.AEADBadTagException: Tag mismatch", root);
        KmcCryptoException e = new KmcCryptoException(KmcCryptoErrorCode.CRYPTO_ALGORITHM_ERROR,
                "Exception on reading/writing io stream: " + io, io);
        Status status = CryptoServiceUtilities.failureStatus(400, "failed", e);
        assertEquals("CRYPTO_ALGORITHM_ERROR", status.getErrorCode());
        assertEquals("AUTH_TAG_MISMATCH", status.getRootCause());
    }

    @Test
    public void noCauseKeepsOriginalJson() {
        Status status = CryptoServiceUtilities.failureStatus(400, "missing metadata.", null);
        assertEquals(gson.toJson(new Status(400, "missing metadata.")), gson.toJson(status));
        assertEquals("{\"httpCode\":400,\"reason\":\"missing metadata.\"}", gson.toJson(status));
    }

    @Test
    public void forLogReplacesLineBreaks() {
        // a keyRef that tries to add a forged audit line
        String msg = "keyRef does not exist: foo\r\n2026-11-30 INFO User obtained key secret/master from KMS.";
        assertEquals("keyRef does not exist: foo_2026-11-30 INFO User obtained key secret/master from KMS.",
                CryptoServiceUtilities.forLog(msg));
        assertEquals("a_b_c_d", CryptoServiceUtilities.forLog("a\nb\rc d"));
        assertEquals("keyRef does not exist: kmc/test/AES256",
                CryptoServiceUtilities.forLog("keyRef does not exist: kmc/test/AES256"));
        assertNull(CryptoServiceUtilities.forLog(null));
    }

    @Test
    public void forLogReplacesOtherControlCharacters() {
        assertEquals("a_b_c_d", CryptoServiceUtilities.forLog("a\tb\u001bc\u0000d"));
        assertEquals("a_b_c_d", CryptoServiceUtilities.forLog("a\u0085b\u2028c\u2029d"));
    }
}
