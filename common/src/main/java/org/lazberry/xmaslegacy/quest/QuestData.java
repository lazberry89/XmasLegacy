package org.lazberry.xmaslegacy.quest;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A player's quest progress, kept in {@code User} so it follows them across servers. Saved as JSON.
 * A finished quest pays only when the player claims it in the quest window.
 */
public class QuestData {
	/** Ids of starter quests already done. */
	private Set<String> starterDone = new HashSet<>();
	/** Ids of starter quests whose reward was paid. Null only in JSON saved before claiming existed. */
	private Set<String> starterClaimed = new HashSet<>();
	/** The day ({@code yyyy-MM-dd}, KST) {@link #daily} was drawn for; null before the first draw. */
	private @Nullable String dailyDate;
	private List<Daily> daily = new ArrayList<>();
	/** How far each mission title not won yet is, by its name. Concurrent: it changes all the time while saves read it. */
	private ConcurrentHashMap<String, Integer> titles = new ConcurrentHashMap<>();

	/**
	 * No no-arg constructor on purpose: Gson then skips the field initializers, so a field missing from old JSON
	 * stays null and can be told apart from an empty one (see {@link #starterClaimed()}).
	 */
	private QuestData(boolean fresh) {}

	public static @NotNull QuestData create() {
		return new QuestData(true);
	}

	/** @param id the daily kind; goal is rolled when drawn */
	public static final class Daily {
		private String id;
		private int goal;
		private int progress;
		/** Null in JSON saved before claiming existed: those paid when done. */
		private Boolean claimed = false;

		public Daily(@NotNull String id, int goal) {
			this.id = id;
			this.goal = goal;
		}

		public @NotNull String id() { return id; }
		public int goal() { return goal; }
		public int progress() { return progress; }
		public boolean done() { return progress >= goal; }
		public boolean claimed() { return claimed == null ? done() : claimed; }

		/** @return true if this call finished it */
		public boolean add(int amount) {
			if (done() || amount <= 0) return false;
			if (claimed == null) claimed = false; // old and unfinished: finishing it now is paid by clicking
			progress = Math.min(goal, progress + amount);
			return done();
		}

		/** @return true if it was done and not paid yet; it is paid from now on */
		public boolean claim() {
			if (!done() || claimed()) return false;
			claimed = true;
			return true;
		}
	}

	public boolean isStarterDone(@NotNull String id) {
		return starterDone().contains(id);
	}

	/** @return true if it was not done before */
	public boolean finishStarter(@NotNull String id) {
		return starterDone().add(id);
	}

	public boolean isStarterClaimed(@NotNull String id) {
		return starterClaimed().contains(id);
	}

	/** @return true if it was done and not paid yet; it is paid from now on */
	public boolean claimStarter(@NotNull String id) {
		return isStarterDone(id) && starterClaimed().add(id);
	}

	public int starterCount() {
		return starterDone().size();
	}

	public int starterClaimedCount() {
		return starterClaimed().size();
	}

	public @Nullable String dailyDate() {
		return dailyDate;
	}

	public @NotNull List<Daily> daily() {
		if (daily == null) daily = new ArrayList<>();
		return daily;
	}

	public void newDaily(@NotNull String date, @NotNull List<Daily> drawn) {
		dailyDate = date;
		daily = new ArrayList<>(drawn);
	}

	/** @return true once the goal is reached, also on every later call until {@link #forgetTitle} */
	public boolean addTitle(@NotNull String title, int amount, int goal) {
		if (titles == null) titles = new ConcurrentHashMap<>();
		return titles.merge(title, Math.min(amount, goal), (a, b) -> (int) Math.min((long) a + b, goal)) >= goal;
	}

	public void forgetTitle(@NotNull String title) {
		if (titles != null) titles.remove(title);
	}

	// Gson leaves fields missing from old JSON null.
	private Set<String> starterDone() {
		if (starterDone == null) starterDone = new HashSet<>();
		return starterDone;
	}

	/** Old JSON has none: everything done back then was paid right away. */
	private Set<String> starterClaimed() {
		if (starterClaimed == null) starterClaimed = new HashSet<>(starterDone());
		return starterClaimed;
	}
}
