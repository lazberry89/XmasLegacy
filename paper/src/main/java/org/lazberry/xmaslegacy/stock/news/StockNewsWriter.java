package org.lazberry.xmaslegacy.stock.news;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.lazberry.xmaslegacy.framework.annotation.ConsumableClass;
import org.lazberry.xmaslegacy.stock.Stock;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Request and response for one line of stock news: Claude (/v1/messages) or any OpenAI-compatible /chat/completions. */
@ConsumableClass
public final class StockNewsWriter {
	private static final int MAX_LINES = 3, MAX_LENGTH = 180;
	private static final String SYSTEM = """
			너는 마인크래프트 서버 '크리아' 마을의 신문 기자다. 빙하기로 문명이 무너진 뒤 살아남은 사람들이 세운 마을이다.
			먼저 종목 하나를 골라 주가가 오를지(up) 내릴지(down), 얼마나 크게(small, medium, large) 움직일지 정한다.
			그다음 그 이유가 되는 짧은 기사를 지어 news에 쓴다. 독자는 기사를 읽고 어느 종목이 오를지 내릴지 추리하는 재미로 읽는다.

			기사는 줄글 3줄 이상이며, 줄 사이를 줄바꿈(\\n)으로 나눈다.
			1줄: 마을이나 바깥 설원에서 벌어진 사건 하나를 직접 지어낸다. (날씨, 발견, 사고, 소문, 행사, 낯선 방문객 등)
			2줄: 그 사건 때문에 마을 사람들 사이에 무슨 일이 벌어졌는지 쓴다.
			3줄: 그 일이 고른 종목의 일터나 상품에 어떤 그림자나 빛을 드리우는지 암시하며 끝낸다.

			- 각 줄은 한국어 한 문장, 45자 이내.
			- 의미심장하고 돌려 말하되, 정답은 반드시 본문에서 해석할 수 있어야 한다.
			  종목 이름은 쓰지 않고, 그 종목의 업종, 상품, 일터를 떠올리게 하는 단서를 하나 이상 넣는다.
			  단서는 고른 종목 하나에만 들어맞아야 하고, 오를지 내릴지는 사건이 그 종목에 좋은 일인지 나쁜 일인지로 드러낸다.
			- 주가, 주식, 상승, 하락, 급등, 폭락, 매수, 매도, 숫자 퍼센트는 쓰지 않는다.
			- 사건의 크기는 strength에 맞춘다. large는 드물게 쓴다.
			- 실존 인물, 실제 회사, 정치, 종교, 혐오, 성적인 내용은 쓰지 않는다.
			- 최근 뉴스와 종목, 방향, 소재가 겹치지 않게 하고 up과 down을 고르게 쓴다.
			""";

	private StockNewsWriter() {}

	public static boolean isClaude(String url) {
		return url.endsWith("/messages");
	}

	public static String request(String url, String model, Collection<Stock> stocks, List<String> recent) {
		StringBuilder prompt = new StringBuilder("종목 (상장가 대비 현재가):\n");
		JsonArray names = new JsonArray();
		for (Stock stock : stocks) {
			names.add(stock.getName());
			prompt.append("- %s: %.0f%%%n".formatted(stock.getName(), stock.getCurrentPrice() / stock.getInitPrice() * 100));
		}
		prompt.append("\n최근 뉴스:\n").append(recent.isEmpty() ? "없음" : String.join("\n", recent));

		JsonObject properties = new JsonObject();
		properties.add("stock", enumOf(names));
		properties.add("direction", enumOf(array("up", "down")));
		properties.add("strength", enumOf(array("small", "medium", "large")));
		properties.add("news", object("type", "string"));

		JsonObject schema = object("type", "object");
		schema.add("properties", properties);
		schema.add("required", array("stock", "direction", "strength", "news"));
		schema.addProperty("additionalProperties", false);

		JsonObject format = object("type", "json_schema");
		format.add("schema", schema);
		JsonObject output = object("effort", "low");
		output.add("format", format);

		JsonObject message = object("role", "user");
		message.addProperty("content", prompt.toString());
		JsonArray messages = new JsonArray();
		messages.add(message);

		JsonObject body = object("model", model);
		if (!isClaude(url)) {
			// Only fields every compatible service knows, so the schema goes in as text.
			JsonObject system = object("role", "system");
			system.addProperty("content", SYSTEM + "\n설명 없이 이 JSON 스키마에 맞는 JSON 하나만 답하라:\n" + schema);
			messages = new JsonArray();
			messages.add(system);
			messages.add(message);
			body.add("messages", messages);
			return body.toString();
		}
		body.addProperty("max_tokens", 8000); // thinking counts too
		body.addProperty("system", SYSTEM);
		body.add("output_config", output);
		body.add("messages", messages);
		return body.toString();
	}

	/** @throws RuntimeException if the response holds no usable news (refused, cut off, unexpected shape) */
	public static StockNews parse(String response) throws IllegalStateException {
		JsonObject root = JsonParser.parseString(response).getAsJsonObject();
		if (root.has("choices")) {
			JsonObject choice = root.getAsJsonArray("choices").get(0).getAsJsonObject();
			String finish = choice.get("finish_reason").getAsString();
			if (!finish.equals("stop")) throw new IllegalStateException("finish_reason: " + finish);
			return news(choice.getAsJsonObject("message").get("content").getAsString());
		}

		String stop = root.get("stop_reason").getAsString();
		if (!stop.equals("end_turn")) throw new IllegalStateException("stop_reason: " + stop);

		for (JsonElement block : root.getAsJsonArray("content")) {
			JsonObject content = block.getAsJsonObject();
			if (content.get("type").getAsString().equals("text")) return news(content.get("text").getAsString());
		}
		throw new IllegalStateException("no text in the response");
	}

	private static StockNews news(String text) throws IllegalStateException {
		// Without an enforced schema, models like to wrap the JSON in ``` fences.
		int start = text.indexOf('{'), end = text.lastIndexOf('}');
		if (start < 0 || end < start) throw new IllegalStateException("no JSON in the response");

		JsonObject news = JsonParser.parseString(text.substring(start, end + 1)).getAsJsonObject();
		// Up to 3 lines; colour codes and other whitespace are dropped.
		String headline = news.get("news").getAsString().replace("§", "").lines()
				.map(line -> line.replaceAll("\\s+", " ").strip()).filter(line -> !line.isEmpty())
				.limit(MAX_LINES).collect(java.util.stream.Collectors.joining("\n"));
		if (headline.isEmpty()) throw new IllegalStateException("empty news");
		if (headline.length() > MAX_LENGTH) headline = headline.substring(0, MAX_LENGTH);
		return new StockNews(news.get("stock").getAsString(),
				rate(news.get("direction").getAsString(), news.get("strength").getAsString()), headline);
	}

	private static double rate(String direction, String strength) throws IllegalStateException {
		var random = ThreadLocalRandom.current();
		double up = switch (strength) {
			case "small" -> random.nextDouble(0.10, 0.20);
			case "medium" -> random.nextDouble(0.20, 0.40);
			case "large" -> random.nextDouble(0.40, 0.80);
			default -> throw new IllegalStateException("strength: " + strength);
		};
		return switch (direction) {
			case "up" -> up;
			case "down" -> 1 / (1 + up) - 1; // cancels an equally strong rise
			default -> throw new IllegalStateException("direction: " + direction);
		};
	}

	private static JsonObject enumOf(JsonArray values) {
		JsonObject type = object("type", "string");
		type.add("enum", values);
		return type;
	}

	private static JsonArray array(String... values) {
		JsonArray array = new JsonArray();
		for (String value : values) array.add(value);
		return array;
	}

	private static JsonObject object(String key, String value) {
		JsonObject object = new JsonObject();
		object.addProperty(key, value);
		return object;
	}
}
