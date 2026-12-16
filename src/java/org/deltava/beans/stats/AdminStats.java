// Copyright 2026 Global Virtual Airlines Group. All Rights Reserved.
package org.deltava.beans.stats;

import java.time.Instant;

import org.deltava.beans.*;

import org.deltava.util.cache.Cacheable;

/**
 * A bean to store aggregated Admin log entry statistics. 
 * @author Luke
 * @version 13.1
 * @since 13.1
 * @see AdminLogEntry
 */

public class AdminStats implements UseCount, AuthoredBean, Cacheable {
	
	private final int _userID;
	private final int _count;
	private int _days;
	private Instant _lastAction;

	/**
	 * Creates the bean.
	 * @param userID the user's database ID
	 * @param cnt the action count 
	 */
	public AdminStats(int userID, int cnt) {
		super();
		_userID = userID;
		_count = cnt;
	}
	
	/**
	 * Returns the number of days where actions were performed.
	 * @return the number of days
	 */
	public int getDays() {
		return _days;
	}
	
	/**
	 * Returns the date of the last performed action.
	 * @return the date/time of the last action
	 */
	public Instant getLastAction() {
		return _lastAction;
	}

	@Override
	public int getAuthorID() {
		return _userID;
	}
	
	/**
	 * Updates the number of days where actions were performed.
	 * @param days the number of days
	 */
	public void setDays(int days) {
		_days = days;
	}
	
	/**
	 * Returns the date of the last performed action.
	 * @param dt the date/time of the last action
	 */
	public void setLastAction(Instant dt) {
		_lastAction = dt;
	}

	@Override
	public void setAuthorID(int id) {
		throw new UnsupportedOperationException();
	}

	@Override
	public int getUseCount() {
		return _count;
	}
	
	@Override
	public Object cacheKey() {
		return Integer.valueOf(_userID);
	}
}