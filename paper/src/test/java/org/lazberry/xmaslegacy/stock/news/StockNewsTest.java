package org.lazberry.xmaslegacy.stock.news;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.lazberry.xmaslegacy.stock.Stock;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockNewsTest {
	private static String response(String stop, String direction, String strength) {
		JsonObject news = new JsonObject();
		news.addProperty("stock", "광산");
		news.addProperty("direction", direction);
		news.addProperty("strength", strength);
		news.addProperty("news", "갱도 깊은 곳에서 §c낯선 소리가\n들린다");
		JsonObject text = new JsonObject();
		text.addProperty("type", "text");
		text.addProperty("text", news.toString());
		return "{\"stop_reason\":\"" + stop + "\",\"content\":[{\"type\":\"thinking\",\"thinking\":\"\"}," + text + "]}";
	}

	@Test
	void requestListsTheStocksAsTheOnlyChoices() {
		JsonObject body = JsonParser.parseString(StockNewsWriter.request("https://api.anthropic.com/v1/messages", "some-model",
				List.of(new Stock("광산", 1000), new Stock("어시장", 500)), List.of())).getAsJsonObject();

		assertEquals("some-model", body.get("model").getAsString());
		var schema = body.getAsJsonObject("output_config").getAsJsonObject("format").getAsJsonObject("schema");
		assertEquals("[\"광산\",\"어시장\"]", schema.getAsJsonObject("properties").getAsJsonObject("stock").get("enum").toString());
		assertFalse(schema.get("additionalProperties").getAsBoolean());
		assertTrue(body.getAsJsonArray("messages").get(0).getAsJsonObject().get("content").getAsString().contains("광산: 100%"));
	}

	@Test
	void otherServicesUseChatCompletions() {
		JsonObject body = JsonParser.parseString(StockNewsWriter.request("https://api.openai.com/v1/chat/completions", "other",
				List.of(new Stock("광산", 1000)), List.of())).getAsJsonObject();
		assertEquals(java.util.Set.of("model", "messages"), body.keySet());
		var messages = body.getAsJsonArray("messages");
		assertEquals("system", messages.get(0).getAsJsonObject().get("role").getAsString());
		assertTrue(messages.get(0).getAsJsonObject().get("content").getAsString().contains("\"enum\":[\"광산\"]"));
		assertTrue(messages.get(1).getAsJsonObject().get("content").getAsString().contains("광산: 100%"));

		StockNews news = StockNewsWriter.parse(chat("stop",
				"```json\n{\"stock\":\"광산\",\"direction\":\"up\",\"strength\":\"small\",\"news\":\"소식\"}\n```"));
		assertEquals("광산", news.stock());
		assertEquals("소식", news.headline());
		assertThrows(RuntimeException.class, () -> StockNewsWriter.parse(chat("length", "{}")));
		assertThrows(RuntimeException.class, () -> StockNewsWriter.parse(chat("stop", "죄송합니다")));
		assertThrows(RuntimeException.class, () -> StockNewsWriter.parse("{\"choices\":[]}"));
	}

	private static String chat(String finish, String content) {
		JsonObject message = new JsonObject();
		message.addProperty("role", "assistant");
		message.addProperty("content", content);
		return "{\"choices\":[{\"finish_reason\":\"" + finish + "\",\"message\":" + message + "}]}";
	}

	@Test
	void parsesNewsAndRejectsTheRest() {
		for (int i = 0; i < 200; i++) {
			StockNews up = StockNewsWriter.parse(response("end_turn", "up", "large"));
			assertEquals("광산", up.stock());
			assertEquals("갱도 깊은 곳에서 c낯선 소리가\n들린다", up.headline());
			assertTrue(up.rate() >= 0.4 && up.rate() < 0.8);
			double down = StockNewsWriter.parse(response("end_turn", "down", "small")).rate();
			assertTrue(down > -0.17 && down < -0.09, "down " + down);
		}
		assertThrows(RuntimeException.class, () -> StockNewsWriter.parse(response("refusal", "up", "small")));
		assertThrows(RuntimeException.class, () -> StockNewsWriter.parse(response("end_turn", "sideways", "small")));
		assertThrows(RuntimeException.class, () -> StockNewsWriter.parse("{\"stop_reason\":\"end_turn\",\"content\":[]}"));
	}

	@Test
	void everyNewsIsAppliedOnceBeforeTheMarketCloses() {
		for (int run = 0; run < 200; run++) {
			Stock stock = new Stock("광산", 1000);
			Map<String, Stock> stocks = Map.of("광산", stock);
			StockNewsQueue queue = new StockNewsQueue();
			queue.add(new StockNews("광산", 0.2, "a"));
			queue.add(new StockNews("광산", 0.2, "a")); // equal news still counts twice
			queue.add(new StockNews("없어진 종목", 0.5, "b"));
			assertFalse(queue.apply(0, name -> Optional.ofNullable(stocks.get(name))));

			for (int left = 50; left >= 1; left--) queue.apply(1.0 / left, name -> Optional.ofNullable(stocks.get(name)));

			assertTrue(queue.getPending().isEmpty());
			assertEquals(1440, stock.getCurrentPrice(), 1e-6);
			assertEquals(1440, stock.getBasePrice(), 1e-6);
		}
	}

	@Test
	void urgentNewsMovesAtTheNextUpdate() {
		Stock mine = new Stock("광산", 1000);
		StockNewsQueue queue = new StockNewsQueue();
		queue.add(new StockNews("광산", 0.5, "느긋한 소식"));
		queue.addUrgent(new StockNews("광산", 0.2, "급한 소식"));

		assertTrue(queue.apply(0, name -> Optional.of(mine)));
		assertEquals(1200, mine.getCurrentPrice(), 0.001);
		assertEquals(List.of(new StockNews("광산", 0.5, "느긋한 소식")), queue.getPending());
	}

	@Test
	void newsKeepsAtMostThreeLines() {
		StockNews news = StockNewsWriter.parse(chat("stop",
				"{\"stock\":\"광산\",\"direction\":\"up\",\"strength\":\"small\",\"news\":\"하나\\n\\n  둘  셋\\n넷\\n다섯\"}"));
		assertEquals("하나\n둘 셋\n넷", news.headline());
	}
}
