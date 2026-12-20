// Copyright 2026 Global Virtual Airlines Group. All Rights Reserved.
package org.deltava.commands.pirep;

import java.sql.Connection;
import java.util.Collection;

import org.apache.logging.log4j.*;

import org.deltava.beans.*;
import org.deltava.beans.acars.*;
import org.deltava.beans.flight.*;
import org.deltava.beans.schedule.*;
import org.deltava.beans.system.Prompt;

import org.deltava.commands.*;
import org.deltava.dao.*;
import org.deltava.dao.http.GetAIAnalysis;

import org.deltava.util.system.SystemData;

/**
 * Calculates an AI analysis of a Flight Report. 
 * @author Luke
 * @version 13.1
 * @since 13.1
 */

public class FlightAnalysisCommand extends AbstractCommand {
	
	private static final Logger log = LogManager.getLogger(FlightAnalysisCommand.class);

    /**
     * Executes the command.
     * @param ctx the Command context
     * @throws CommandException if an error occurs
     */
	@Override
	public void execute(CommandContext ctx) throws CommandException {
		try {
			Connection con = ctx.getConnection();
			
			// Get the Flight Report
			GetFlightReportACARS frdao = new GetFlightReportACARS(con);
			FlightReport fr = frdao.get(ctx.getID(), ctx.getDB());
			if (fr == null)
				throw notFoundException("Invalid Flight Report", ctx.getID());
			
			// Check for ACARS
			if (!fr.hasAttribute(Attribute.ACARS))
				throw notFoundException("Flight Report not using ACARS", ctx.getID());
			
			// Check for analysis
			FlightAnalysis fa = frdao.getAnalysis(fr.getID());
			if (fa != null) {
				CommandResult result = ctx.getResult();
				result.setURL("pirep", null, ctx.getID());
				result.setType(ResultType.REDIRECT);
				result.setSuccess(true);
				return;
			}
			
			// Get the ACARS data
			GetACARSData fidao = new GetACARSData(con);
			FlightInfo info = fidao.getInfo(fr.getDatabaseID(DatabaseID.ACARS));
			if (info == null)
				throw notFoundException("Invalid ACARS Flight", fr.getDatabaseID(DatabaseID.ACARS));
			
			// Get the Pilot
			GetPilot pdao = new GetPilot(con);
			Pilot p = pdao.get(fr.getAuthorID());
			
			// Load Gate data
			GetGates gdao = new GetGates(con);
			gdao.populate(info);
			
			// Load aircraft data
			GetAircraft acdao = new GetAircraft(con);
			Aircraft acInfo = acdao.get(fr.getEquipmentType());
			if (acInfo == null)
				throw notFoundException("Invalid Aircraft", fr.getEquipmentType());
			
			// Load position data and scoring package - we use package for online time calculations as well
			ACARSFlightReport afr = (ACARSFlightReport) fr;
			AircraftPolicyOptions opts = acInfo.getOptions(SystemData.get("airline.code"));
			ScorePackage pkg = new ScorePackage(acInfo, afr, p, info.getRunwayD(), info.getRunwayA(), opts);
			pkg.setGates(info.getGateD(), info.getGateA());

			// Get poisition data
			GetACARSPositions posdao = new GetACARSPositions(con);
			ArchiveMetadata md = posdao.getArchiveInfo(info.getID());
			if (!info.getArchived() || (md != null)) {
				Collection<GeospaceLocation> positions = posdao.getRouteEntries(info.getID(), true, info.getArchived());
				positions.stream().filter(ACARSRouteEntry.class::isInstance).map(ACARSRouteEntry.class::cast).forEach(pkg::add);
			}

			// Get the summarization prompt
			GetSystemData ptdao = new GetSystemData(con);
			Prompt pr = ptdao.getPrompt("FLIGHTSUMMARY", ctx.getDB());

			// Generate the analysis
			try {
				GetAIAnalysis aidao = new GetAIAnalysis(pkg);
				aidao.setConnectTimeout(2750);
				aidao.setReadTimeout(47500);
				aidao.setPrompt(pr);
				fa = aidao.execute();
				fr.addStatusUpdate(ctx.getUser().getID(), HistoryType.SYSTEM, String.format("Generated AI Flight Summary - %dms", Long.valueOf(fa.getGenerationTime())));
			} catch (DAOException de) {
				log.atWarn().withThrowable(de).log("Error loading AI analysis - {}", de.getMessage());
				fa = new FlightAnalysis(fr.getID(), de.getMessage());
			}

			// Save the analysis
			ctx.startTX();
			afr.setAnalysis(fa);
			if (fa.getScore() > 0) {
				SetFlightReport frwdao = new SetFlightReport(con);
				frwdao.writeHistory(fr.getStatusUpdates(), ctx.getDB());
				frwdao.writeAnalysis(fa, ctx.getDB());
			}

			ctx.commitTX();
		} catch (DAOException de) {
			ctx.rollbackTX();
			throw new CommandException(de);
		} finally {
			ctx.release();
		}
		
		// Forward to the Flight Report
		CommandResult result = ctx.getResult();
		result.setURL("pirep", null, ctx.getID());
		result.setType(ResultType.REDIRECT);
		result.setSuccess(true);
	}
}