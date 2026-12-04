package fm.mrc.campusride;

import com.google.android.gms.maps.model.LatLng;

import org.junit.Test;

import java.util.List;

import fm.mrc.campusride.service.CampusUtils;
import fm.mrc.campusride.service.MapsRoutesHelper;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class CampusUtilsTest {

    @Test
    public void resolveCoords_findsTunisianCampusAndCities() {
        LatLng insat = CampusUtils.resolveCoords("Tunis", "INSAT Tunis", null, null);
        assertNotNull(insat);
        assertEquals(36.8429, insat.latitude, 0.001);

        LatLng nabeul = CampusUtils.resolveCoords("Nabeul", "", null, null);
        assertNotNull(nabeul);
        assertEquals(36.4513, nabeul.latitude, 0.001);
    }

    @Test
    public void universityDomainVerification_works() {
        assertTrue(CampusUtils.isUniversityVerifiedDomain(CampusUtils.extractUniversityDomain("etudiant@insat.ucar.tn")));
        assertTrue(CampusUtils.isUniversityVerifiedDomain(CampusUtils.extractUniversityDomain("sara@isetn.rnu.tn")));
        assertFalse(CampusUtils.isUniversityVerifiedDomain(CampusUtils.extractUniversityDomain("user@gmail.com")));
    }

    @Test
    public void polylineDecoder_decodesPoints() {
        List<LatLng> pts = MapsRoutesHelper.decodePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@");
        assertEquals(3, pts.size());
        assertEquals(38.5, pts.get(0).latitude, 0.01);
        assertEquals(-120.2, pts.get(0).longitude, 0.01);
    }
}
