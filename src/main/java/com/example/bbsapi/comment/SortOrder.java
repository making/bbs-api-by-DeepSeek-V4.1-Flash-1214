package com.example.bbsapi.comment;

/**
 * Sort order for comment listings.
 */
public enum SortOrder {

	/** Newest comments first. */
	NEWEST("DESC"),

	/** Oldest comments first. */
	OLDEST("ASC");

	private final String direction;

	SortOrder(String direction) {
		this.direction = direction;
	}

	/**
	 * Returns the SQL sort direction for this order.
	 * @return {@code ASC} or {@code DESC}
	 */
	public String direction() {
		return this.direction;
	}

}
