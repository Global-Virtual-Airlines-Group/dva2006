// Copyright 2026 Global Virtual Airlines Group. All Rights Reserved.
package org.deltava.beans.stats;

import org.deltava.beans.*;

/**
 * A record to track Aicraft SDK usage.
 * @author Luke
 * @version 13.1
 * @param name the SDK name
 * @param useCount  the usage count
 * @since 13.1
 */

public record SDKUsage(String name, int useCount) implements UseCount, ComboAlias {

	@Override
	public int getUseCount() {
		return useCount; 
	}

	@Override
	public boolean equals(Object o) {
		return (o instanceof SDKUsage su) && (name.equals(su.name));
	}

	@Override
	public int hashCode() {
		return name.hashCode();
	}

	@Override
	public String toString() {
		return name;
	}

	@Override
	public String getComboAlias() {
		return name;
	}

	@Override
	public String getComboName() {
		StringBuilder buf = new StringBuilder(name);
		buf.append(" (").append(useCount).append(')');
		return buf.toString();
	}
}