/**
 *	Copyright 2026 Tony Bringardner
 *
 *	Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with the License.
 *	You may obtain a copy of the License at
 *
 *	http://www.apache.org/licenses/LICENSE-2.0
 *
 *	Unless required by applicable law or agreed to in writing, software distributed under the License is distributed
 *	on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for
 *	the specific language governing permissions and limitations under the License.
 */
package us.bringardner.parley.json;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

public class TestBuildAndWrite {

	@Test
	public void buildsInTheOrderGiven() {
		JsonObject o = ParleyJson.object()
				.put("name", "fsh")
				.put("size", 5L)
				.put("ratio", 5.0)
				.put("ok", true)
				.putNull("none")
				.put("list", ParleyJson.array().add(1L).add("two").add(3.5).add(false).addNull().add(ParleyJson.object().put("k", "v").build()).build())
				.build();
		assertEquals("{\"name\":\"fsh\",\"size\":5,\"ratio\":5.0,\"ok\":true,\"none\":null,\"list\":[1,\"two\",3.5,false,null,{\"k\":\"v\"}]}", o.toString());
		assertEquals(o, Json.parse(o.toString()));
		assertEquals("two", o.get("list").element(1).string());
	}

	@Test
	public void aNameThatIsPutAgainKeepsItsPlace() {
		JsonObject o = ParleyJson.object().put("a", 1L).put("b", 2L).put("a", 3L).build();
		assertEquals("{\"a\":3,\"b\":2}", o.toString());
	}

	@Test
	public void numbersWriteSoTheyReadBack() {
		assertEquals("5.0", ParleyJson.of(5.0).toString());
		assertEquals(5.0, ParleyJson.of(5.0).toDouble());
		assertEquals("1.0E10", ParleyJson.of(1e10).toString());
		assertEquals(1e10, Json.parse(ParleyJson.of(1e10).toString()).toDouble());
		assertEquals(1.0E-5, Json.parse(ParleyJson.of(1.0E-5).toString()).toDouble());
		assertEquals(Long.MIN_VALUE, ParleyJson.of(Long.MIN_VALUE).toLong());
		assertEquals(Double.MAX_VALUE, Json.parse(ParleyJson.of(Double.MAX_VALUE).toString()).toDouble());
		assertEquals(Double.MIN_VALUE, Json.parse(ParleyJson.of(Double.MIN_VALUE).toString()).toDouble());
		assertThrows(IllegalArgumentException.class, () -> ParleyJson.of(Double.NaN));
		assertThrows(IllegalArgumentException.class, () -> ParleyJson.of(Double.POSITIVE_INFINITY));
		assertThrows(IllegalArgumentException.class, () -> ParleyJson.of(Double.NEGATIVE_INFINITY));
	}

	@Test
	public void nullsAreRefused() {
		assertThrows(NullPointerException.class, () -> ParleyJson.object().put(null, 1L));
		assertThrows(NullPointerException.class, () -> ParleyJson.object().put("a", (String) null));
		assertThrows(NullPointerException.class, () -> ParleyJson.object().put("a", (JsonValue) null));
		assertThrows(NullPointerException.class, () -> ParleyJson.array().add((String) null));
		assertThrows(NullPointerException.class, () -> ParleyJson.array().add((JsonValue) null));
		assertThrows(NullPointerException.class, () -> Json.parse((String) null));
		assertThrows(NullPointerException.class, () -> ParleyJson.quote(null));
	}

	@Test
	public void aValueFromAnotherImplementationIsRefused() {
		JsonValue foreign = StubProvider.value(JsonString.class, "\"x\"");
		assertThrows(IllegalArgumentException.class, () -> ParleyJson.object().put("a", foreign));
		assertThrows(IllegalArgumentException.class, () -> ParleyJson.array().add(foreign));
		assertThrows(IllegalArgumentException.class, () -> Json.toDisplayString(foreign, 2));
	}

	@Test
	public void stringsAreEscaped() {
		assertEquals("\"\\\"\\\\\\b\\f\\n\\r\\t\\u0001\\u001f\"", ParleyJson.quote("\"\\\b\f\n\r\t\u0001\u001f"));
		assertEquals("\"/\u007f\u00e9\u20ac\u2028\"", ParleyJson.quote("/\u007f\u00e9\u20ac\u2028"));
		assertEquals("\"\uD83D\uDE00\"", ParleyJson.quote("\uD83D\uDE00"));
		assertEquals("\"\\ud800\"", ParleyJson.quote("\uD800"));
		assertEquals("\"\\udc00\"", ParleyJson.quote("\uDC00"));
		assertEquals("\"\\udc00\\ud800\"", ParleyJson.quote("\uDC00\uD800"));
		assertEquals("\"a\\ud800b\"", ParleyJson.quote("a\uD800b"));
		String all = "\"\\\b\f\n\r\t\u0001\uD800\uDC00\uDBFF\uD83D\uDE00";
		assertEquals(all, Json.parse(ParleyJson.quote(all)).string());
		assertEquals(all, Json.parse(ParleyJson.of(all).toString()).string());
	}

	@Test
	public void memberNamesAreEscapedToo() {
		JsonObject o = ParleyJson.object().put("a\"b\n", 1L).build();
		assertEquals("{\"a\\\"b\\n\":1}", o.toString());
		assertEquals(1, Json.parse(o.toString()).get("a\"b\n").toInt());
	}

	@Test
	public void displayStringIndents() {
		JsonValue v = Json.parse("{\"a\":[1,2,{}],\"b\":{\"c\":[]},\"d\":\"x\"}");
		String expected = "{\n  \"a\": [\n    1,\n    2,\n    {}\n  ],\n  \"b\": {\n    \"c\": []\n  },\n  \"d\": \"x\"\n}";
		assertEquals(expected, Json.toDisplayString(v, 2));
		assertEquals("{\n \"a\": [\n  1,\n  2,\n  {}\n ],\n \"b\": {\n  \"c\": []\n },\n \"d\": \"x\"\n}", Json.toDisplayString(v, 1));
		assertEquals("{\n\"a\": [\n1,\n2,\n{}\n],\n\"b\": {\n\"c\": []\n},\n\"d\": \"x\"\n}", Json.toDisplayString(v, 0));
		assertEquals("1", Json.toDisplayString(Json.parse("1"), 4));
		assertEquals("[]", Json.toDisplayString(Json.parse("[ ]"), 4));
		assertEquals(v, Json.parse(expected));
	}

	@Test
	public void readsFromReaderAndBytes() throws Exception {
		try (StringReader r = new StringReader("{\"a\":\"\u00e9\"}")) {
			assertEquals("\u00e9", ParleyJson.parse(r).get("a").string());
		}
		byte[] b = "{\"a\":\"\u00e9\u20ac\"}".getBytes(StandardCharsets.UTF_8);
		try (InputStream in = new ByteArrayInputStream(b)) {
			assertEquals("\u00e9\u20ac", ParleyJson.parse(in).get("a").string());
		}
		byte[] bad = {'"', (byte) 0xff, '"'};
		try (InputStream in = new ByteArrayInputStream(bad)) {
			assertThrows(JsonParseException.class, () -> ParleyJson.parse(in));
		}
	}
}
