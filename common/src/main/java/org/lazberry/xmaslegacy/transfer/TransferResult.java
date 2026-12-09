package org.lazberry.xmaslegacy.transfer;

public enum TransferResult {
	SUCCESS,
	/** The proxy tried and the connection failed, or no proxy answered in time. */
	FAIL,
	/** The player is not on the proxy, or the target server is not registered. */
	NOT_FOUND
}
