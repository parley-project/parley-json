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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * RFC 8259 cases, in the style of the JSONTestSuite: y_ must be accepted, n_ must be refused.
 * Everything goes through the public API, so the same tests apply to any implementation.
 */
public class TestConformance {

	private static final String[] ACCEPT = {
		"0", "-0", "1", "-1", "123456789012345678901234567890", "0.5", "-0.5", "1.5e3", "1E+3", "1e-3", "0e0", "1E400",
		"true", "false", "null", "\"\"", "\"a\"", " 1 ", "\t\r\n1\n", "[]", "[ ]", "{}", "{ }", "[1]", "[1,2,3]", "[[]]", "[[],[]]",
		"{\"a\":1}", "{\"a\":1,\"b\":2}", "{\"\":1}", "{\"a\":{\"b\":{}}}", "[null,true,false,\"s\",1,[],{}]",
		"\"\\\"\\\\\\/\\b\\f\\n\\r\\t\"", "\"\\u0041\"", "\"\\u00e9\\u00E9\"", "\"\\uD83D\\uDE00\"", "\"\uD83D\uDE00\"", "\"\u00e9\u20ac\"",
		"\"\\uD800\"", "\"\\uDC00\"", "\"\\uDC00\\uD800\"", "\"\\u0000\"", "\"\u2028\u2029\"", "\"\u007f\"",
		"{\"a\":1,\"A\":2}", "{\"a\\u0062\":1,\"ab2\":1}", "[1 , 2]", "{ \"a\" : 1 , \"b\" : 2 }",
		"\"\\u005C\"", "-1.0e-0", "123e65", "0.0000000000000000000000000001", "[\"a\",\"a\"]",
	};

	private static final String[] REFUSE = {
		"", " ", "\u00a0 1", "1 2", "[1] [2]", "[1]x", "{}}", "]", "}", "[", "{", "[1", "[1,", "[1,]", "[,1]", "[1,,2]", "{\"a\":1,}", "{,}",
		"{\"a\"}", "{\"a\":}", "{a:1}", "{'a':1}", "{\"a\" 1}", "{\"a\":1 \"b\":2}", "{1:1}", "{\"a\":1,\"a\":2}", "{\"a\":1,\"b\":2,\"a\":3}",
		"{\"a\\u0062\":1,\"ab\":2}", "[1 2]", "['a']", "'a'", "\"a", "a\"", "\"\\", "\"\\x\"", "\"\\u12\"", "\"\\u12G4\"", "\"\\u\"", "\"\\U0041\"", "\"\\u\uFF11\uFF11\uFF11\uFF11\"",
		"\"a\nb\"", "\"a\tb\"", "\"\u0001\"", "\"\u001f\"", "\"a\rb\"",
		"01", "-01", "00", "+1", ".5", "5.", "1.", "-", "-.5", "1e", "1e+", "1e-", "1.e3", "1.5.2", "0x10", "1_000", "Infinity", "-Infinity", "NaN", "- 1", "1 .5", "\uFF11",
		"tru", "True", "TRUE", "nul", "Null", "NULL", "falsy", "truex", "nullnull", "undefined", "t", "n",
		"/* c */ 1", "1 // c", "# c", "[1] ,", "\u0000", "\u000b1", "\u000c1", "\uFEFF1", "\u2028 1", "[\"a\"\u0000]",
	};

	@Test
	public void validTextIsAccepted() {
		for(String s : ACCEPT) {
			assertDoesNotThrow(() -> Json.parse(s), "should accept: "+s);
		}
	}

	@Test
	public void invalidTextIsRefused() {
		for(String s : REFUSE) {
			JsonParseException e = assertThrows(JsonParseException.class, () -> Json.parse(s), "should refuse: "+s);
			assertTrue(e.getLine() >= 1 && e.getColumn() >= 1, "no position for: "+s);
		}
	}

	@Test
	public void whatWasAcceptedWritesBackAsTheSameValue() {
		for(String s : ACCEPT) {
			JsonValue first = Json.parse(s);
			String again = first.toString();
			assertEquals(first, Json.parse(again), s);
			assertEquals(again, Json.parse(again).toString(), s);
			assertEquals(first, Json.parse(Json.toDisplayString(first, 2)), s);
			assertEquals(first, Json.parse(Json.toDisplayString(first, 0)), s);
		}
	}

	@Test
	public void errorsSayWhere() {
		JsonParseException e = assertThrows(JsonParseException.class, () -> Json.parse("{\n  \"a\": 1,\n  \"b\": ?\n}"));
		assertEquals(3, e.getLine());
		assertEquals(8, e.getColumn());
		assertEquals(19, e.getPosition());
		e = assertThrows(JsonParseException.class, () -> Json.parse("[1,\r\n2,\r\n"));
		assertEquals(3, e.getLine());
		assertEquals(1, e.getColumn());
		e = assertThrows(JsonParseException.class, () -> Json.parse("{\"a\":1,\n \"a\":2}"));
		assertEquals(2, e.getLine());
		assertEquals(2, e.getColumn());
		assertTrue(e.getMessage().contains("Duplicate"), e.getMessage());
		e = assertThrows(JsonParseException.class, () -> Json.parse("01"));
		assertEquals(1, e.getLine());
		assertEquals(2, e.getColumn());
	}

	@Test
	public void depthIsLimited() {
		assertDoesNotThrow(() -> Json.parse(nest(512)));
		JsonParseException e = assertThrows(JsonParseException.class, () -> Json.parse(nest(513)));
		assertTrue(e.getMessage().contains("512"), e.getMessage());
		assertDoesNotThrow(() -> ParleyJson.parse(nest(600), JsonLimits.defaults().withMaxDepth(600)));
		assertThrows(JsonParseException.class, () -> ParleyJson.parse(nest(4), JsonLimits.defaults().withMaxDepth(3)));
		assertDoesNotThrow(() -> ParleyJson.parse(nest(3), JsonLimits.defaults().withMaxDepth(3)));
		// objects count the same as arrays
		assertThrows(JsonParseException.class, () -> ParleyJson.parse("{\"a\":{\"a\":{\"a\":{}}}}", JsonLimits.defaults().withMaxDepth(3)));
		assertDoesNotThrow(() -> ParleyJson.parse("{\"a\":{\"a\":{}}}", JsonLimits.defaults().withMaxDepth(3)));
		// a flat value is not nesting
		assertDoesNotThrow(() -> ParleyJson.parse("1", JsonLimits.defaults().withMaxDepth(1)));
	}

	private static String nest(int depth) {
		StringBuilder sb = new StringBuilder();
		for(int i=0; i < depth; i++) {
			sb.append('[');
		}
		for(int i=0; i < depth; i++) {
			sb.append(']');
		}
		return sb.toString();
	}

	@Test
	public void aHugelyDeepTextIsAnErrorNotACrash() {
		JsonLimits big = JsonLimits.defaults().withMaxDepth(Integer.MAX_VALUE);
		assertThrows(JsonParseException.class, () -> ParleyJson.parse(nest(2000000), big));
	}

	@Test
	public void numberLengthIsLimited() {
		String ok = repeat('1', 1000);
		String tooLong = repeat('1', 1001);
		assertDoesNotThrow(() -> Json.parse(ok));
		JsonParseException e = assertThrows(JsonParseException.class, () -> Json.parse(tooLong));
		assertTrue(e.getMessage().contains("1000"), e.getMessage());
		assertDoesNotThrow(() -> Json.parse("-"+repeat('1', 999)));
		assertThrows(JsonParseException.class, () -> Json.parse("-"+repeat('1', 1000)));
		assertThrows(JsonParseException.class, () -> Json.parse("1."+repeat('1', 999)));
		assertThrows(JsonParseException.class, () -> Json.parse("[1,"+tooLong+"]"));
		assertDoesNotThrow(() -> ParleyJson.parse(tooLong, JsonLimits.defaults().withMaxNumberLength(2000)));
		assertThrows(JsonParseException.class, () -> ParleyJson.parse("123", JsonLimits.defaults().withMaxNumberLength(2)));
		assertDoesNotThrow(() -> ParleyJson.parse("123", JsonLimits.defaults().withMaxNumberLength(3)));
	}

	private static String repeat(char c, int n) {
		StringBuilder sb = new StringBuilder();
		for(int i=0; i < n; i++) {
			sb.append(c);
		}
		return sb.toString();
	}

	@Test
	public void aLongTextOfManyValuesParses() {
		StringBuilder sb = new StringBuilder("[");
		for(int i=0; i < 50000; i++) {
			if (i > 0) {
				sb.append(',');
			}
			sb.append("{\"id\":").append(i).append(",\"name\":\"n").append(i).append("\"}");
		}
		sb.append(']');
		JsonValue v = Json.parse(sb.toString());
		assertEquals(50000, v.elements().size());
		assertEquals(49999, v.element(49999).get("id").toInt());
		assertEquals("n7", v.element(7).get("name").string());
	}
}
