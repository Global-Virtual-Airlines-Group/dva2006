package org.deltava.beans.assign;

import java.time.Instant;

import org.deltava.beans.*;
import org.deltava.beans.flight.*;
import org.deltava.beans.schedule.*;

public class TestAssignmentInfo extends AbstractBeanTestCase {

    private AssignmentInfo _info;
    
    private Airport _atl;
    private Airport _bhm;
    private Airport _jfk;
    
    @Override
	protected void setUp() throws Exception {
        super.setUp();
        _info = new AssignmentInfo("B737-300");
        setBean(_info);
        
		TZInfo.init("US/Eastern", null, null);
		TZInfo.init("US/Central", null, null);
        
		_atl = new Airport("ATL", "KATL", "Atlanta GA");
		_atl.setLocation(34.6404, -84.4269);
		_atl.setTZ(TZInfo.get("US/Eastern"));
		_bhm = new Airport("BHM", "KBHM", "Birmingham AL");
		_bhm.setLocation(33.5629, -86.7535);
		_bhm.setTZ(TZInfo.get("US/Central"));
		_jfk = new Airport("JFK", "KJFK", "New York-Kennedy NY");
		_jfk.setLocation(40.6397, -73.7789);
		_jfk.setTZ(TZInfo.get("US/Eastern"));
    }

    @Override
	protected void tearDown() throws Exception {
        _info = null;
        super.tearDown();
    }

    public void testProperties() {
        assertEquals("B737-300", _info.getEquipmentType());
        assertEquals(AssignmentStatus.AVAILABLE, _info.getStatus());
        checkProperty("pilotID", Integer.valueOf(0));
        checkProperty("pilotID", Integer.valueOf(8012));
        checkProperty("eventID", Integer.valueOf(0));
        checkProperty("eventID", Integer.valueOf(1234));
        checkProperty("status", AssignmentStatus.RESERVED);
        checkProperty("assignDate", Instant.now());
        checkProperty("completionDate", Instant.now());
        checkProperty("expirationDate", Instant.now());
        _info.setStatus(AssignmentStatus.COMPLETE);
        assertEquals(AssignmentStatus.COMPLETE, _info.getStatus());
        assertEquals("opt3", _info.getRowClassName());
    }
    
    public void testBooleanProperties() {
        assertFalse(_info.isPurgeable());
        assertFalse(_info.isRandom());
        assertFalse(_info.isRepeating());
        _info.setPurgeable(true);
        _info.setRandom(true);
        _info.setRepeating(true);
        assertTrue(_info.isPurgeable());
        assertTrue(_info.isRandom());
        assertTrue(_info.isRepeating());
    }
    
    public void testTimestamp() {
    	Instant now = Instant.now();
        _info.setAssignDate(now);
        assertEquals(now, _info.getAssignDate());
        _info.setCompletionDate(now);
        assertEquals(now, _info.getCompletionDate());
        _info.setExpirationDate(now);
        assertEquals(now, _info.getExpirationDate());
        _info.setAssignDate(null);
        assertNull(_info.getAssignDate());
        _info.setCompletionDate(null);
        assertNull(_info.getCompletionDate());
        _info.setExpirationDate(null);
        assertNull(_info.getExpirationDate());
    }
    
    public void testValidation() {
        validateInput("eventID", Integer.valueOf(-1), IllegalArgumentException.class);
    }
    
    public void testLists() {
        assertNotNull(_info.getAssignments());
        assertNotNull(_info.getFlights());
        assertEquals(0, _info.getAssignments().size());
        assertEquals(0, _info.getFlights().size());
        
        AssignmentLeg a = new AssignmentLeg(new Airline("DVA", "Delta Virtual"), 129, 1);
        _info.addAssignment(a);
        assertEquals(1, _info.getAssignments().size());
        assertSame(a, _info.getAssignments().iterator().next());
        
        FlightReport fr = new FlightReport(new Airline("DVA", "Delta Virtual"), 123, 1);
        _info.addFlight(fr);
        assertEquals(1, _info.getFlights().size());
        assertSame(fr, _info.getFlights().iterator().next());
        assertEquals(0, fr.getDatabaseID(DatabaseID.PILOT));
        
        _info.setPilotID(1234);
        fr = new FlightReport(new Airline("DVA", "Delta Virtual"), 129, 1);
        _info.addFlight(fr);
        assertEquals(2, _info.getFlights().size());
        assertEquals(_info.getPilotID(), fr.getDatabaseID(DatabaseID.PILOT));
    }
    
    public void testRemove() {
    	
        FlightReport fr = new FlightReport(new Airline("DVA", "Delta Virtual"), 123, 1);
        fr.setAirportD(_atl);
        fr.setAirportA(_jfk);
        _info.addAssignment(new AssignmentLeg(fr));
        _info.addFlight(fr);
        assertEquals(1, _info.getAssignments().size());
        assertEquals(1, _info.getFlights().size());

        FlightReport fr2 = new FlightReport(new Airline("DVA", "Delta Virtual"), 123, 2);
        fr2.setAirportD(_jfk);
        fr2.setAirportD(_bhm);
        _info.addAssignment(new AssignmentLeg(fr2));
        _info.addFlight(fr2);
        assertEquals(2, _info.getAssignments().size());
        assertEquals(2, _info.getFlights().size());
        
        FlightReport fr3 = new FlightReport(new Airline("DVA", "Delta Virtual"), 123, 3);
        fr3.setAirportD(_atl);
        fr3.setAirportA(_jfk);
        assertEquals(FlightStatus.DRAFT, fr3.getStatus());
        _info.addAssignment(new AssignmentLeg(fr3));
        _info.addFlight(fr3);
        assertEquals(3, _info.getAssignments().size());
        assertEquals(3, _info.getFlights().size());

        RoutePair rp = RoutePair.of(_atl, _jfk);
        assertTrue(rp.matches(fr));
        assertTrue(rp.matches(fr3));
        
        _info.remove(rp);
        assertEquals(2, _info.getAssignments().size());
        assertEquals(2, _info.getFlights().size());
        
        fr3.setStatus(FlightStatus.SUBMITTED);
        
        _info.remove(rp);
        assertEquals(2, _info.getAssignments().size());
        assertEquals(2, _info.getFlights().size());
        
        fr3.setStatus(FlightStatus.DRAFT);
        _info.remove(rp);
        assertEquals(1, _info.getAssignments().size());
        assertEquals(1, _info.getFlights().size());
    }
}