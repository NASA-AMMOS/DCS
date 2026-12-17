package gov.nasa.jpl.ammos.asec.kmc.format;

import gov.nasa.jpl.ammos.asec.kmc.api.ex.KmcException;
import gov.nasa.jpl.ammos.asec.kmc.api.sa.FrameType;
import gov.nasa.jpl.ammos.asec.kmc.api.sa.ISecAssn;
import gov.nasa.jpl.ammos.asec.kmc.api.sa.ServiceType;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * CSV input service type tests
 */
public class SaCsvInputServiceTypeTest {

    private static String csvWithSt(String... sts) {
        String header = "\"spi\",\"scid\",\"vcid\",\"tfvn\",\"mapid\",\"sa_state\",\"st\",\"shivf_len\"," +
                "\"shsnf_len\",\"shplf_len\",\"stmacf_len\",\"ecs\",\"ekid\",\"iv_len\",\"iv\",\"acs\"," +
                "\"akid\",\"abm_len\",\"abm\",\"arsn_len\",\"arsn\",\"arsnw\",\"type\"\n";
        String rest = ",\"12\",\"0\",\"0\",\"16\",\"0x01\",\"130\",\"12\",\"0x000000000000000000000001\"," +
                "\"0x00\",\"\",\"1\",\"0x00\",\"0\",\"0x00\",\"5\",\"TC\"\n";
        StringBuilder csv = new StringBuilder(header);
        for (int i = 0; i < sts.length; i++) {
            csv.append("\"").append(i + 1).append("\",\"46\",\"").append(i).append("\",\"0\",\"0\",\"3\",\"")
                    .append(sts[i]).append("\"").append(rest);
        }
        return csv.toString();
    }

    @Test
    public void testParseServiceTypeNumberOrName() throws KmcException {
        List<ISecAssn> sas = new SaCsvInput().parseCsv(
                new StringReader(csvWithSt("2", "AUTHENTICATION", "authenticated_encryption")), FrameType.TC);
        assertEquals(3, sas.size());
        assertEquals(ServiceType.AUTHENTICATION, sas.get(0).getServiceType());
        assertEquals(ServiceType.AUTHENTICATION, sas.get(1).getServiceType());
        assertEquals(ServiceType.AUTHENTICATED_ENCRYPTION, sas.get(2).getServiceType());
    }

    @Test
    public void testParseServiceTypeInvalidName() {
        SaCsvInput input = new SaCsvInput();
        assertThrows(KmcException.class,
                () -> input.parseCsv(new StringReader(csvWithSt("BOGUS")), FrameType.TC));
        assertThrows(KmcException.class,
                () -> input.parseCsv(new StringReader(csvWithSt("UNKNOWN")), FrameType.TC));
    }
}
