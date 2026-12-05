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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Reading values, and what each wrong read says.
 */
public class TestAccess {

	private static final JsonValue DOC = Json.parse(
			"{\n \"name\": \"fsh\",\n \"size\": 5,\n \"ratio\": 5.0,\n \"big\": 3000000000,\n \"ok\": true,\n \"none\": null,\n"
			+ " \"list\": [10, 20, {\"x\": \"y\"}],\n \"a b\": 1\n}");

	@Test
	public void readsEachKind() {
		assertEquals("fsh", DOC.get("name").string());
		assertEquals(5, DOC.get("size").toInt());
		assertEquals(5L, DOC.get("size").toLong());
		assertEquals(5.0, DOC.get("size").toDouble());
		assertTrue(DOC.get("ok").bool());
		assertEquals(3, DOC.get("list").elements().size());
		assertEquals(20, DOC.get("list").element(1).toInt());
		assertEquals("y", DOC.get("list").element(2).get("x").string());
		assertEquals(3000000000L, DOC.get("big").toLong());
	}

	@Test
	public void exactRepresentationDecidesIfANumberFits() {
		assertEquals(5, DOC.get("ratio").toInt());
		assertEquals(5L, DOC.get("ratio").toLong());
		assertEquals(5, Json.parse("5e0").toInt());
		assertEquals(1000, Json.parse("1e3").toInt());
		assertEquals(123, Json.parse("123.0").toInt());
		assertThrows(JsonAssertionException.class, () -> Json.parse("345.6").toInt());
		assertThrows(JsonAssertionException.class, () -> Json.parse("345.6").toLong());
		assertEquals(345.6, Json.parse("345.6").toDouble());
		assertThrows(JsonAssertionException.class, () -> DOC.get("big").toInt());
		assertEquals(Integer.MAX_VALUE, Json.parse("2147483647").toInt());
		assertThrows(JsonAssertionException.class, () -> Json.parse("2147483648").toInt());
		assertEquals(Integer.MIN_VALUE, Json.parse("-2147483648").toInt());
		assertEquals(Long.MIN_VALUE, Json.parse("-9223372036854775808").toLong());
		assertThrows(JsonAssertionException.class, () -> Json.parse("9223372036854775808").toLong());
		assertEquals(9.223372036854775808E18, Json.parse("9223372036854775808").toDouble());
		assertThrows(JsonAssertionException.class, () -> Json.parse("1e999").toDouble());
		assertThrows(JsonAssertionException.class, () -> Json.parse("1e999").toLong());
		assertEquals(0, Json.parse("-0").toInt());
	}

	@Test
	public void numbersKeepTheirText() {
		assertEquals("5.0", Json.parse("5.0").toString());
		assertEquals("1E+3", Json.parse("1E+3").toString());
		assertEquals("-0", Json.parse("-0").toString());
		assertEquals("123456789012345678901234567890", Json.parse("123456789012345678901234567890").toString());
		assertEquals(new BigDecimal("0.1"), ParleyJson.decimal(Json.parse("0.1")));
		assertEquals(5, ParleyJson.number(Json.parse("5")));
		assertEquals(5.0, ParleyJson.number(Json.parse("5.0")));
	}

	@Test
	public void missingAndAbsent() {
		assertFalse(DOC.getOrAbsent("nope").isPresent());
		assertTrue(DOC.getOrAbsent("name").isPresent());
		assertEquals("fsh", DOC.getOrAbsent("name").get().string());
		JsonAssertionException e = assertThrows(JsonAssertionException.class, () -> DOC.get("nope"));
		assertTrue(e.getMessage().contains("nope"), e.getMessage());
		assertEquals("$", e.getPath());
		assertTrue(e.getMessage().contains("line 1, column 1"), e.getMessage());
	}

	@Test
	public void nullIsPresentButHasNoValue() {
		assertFalse(DOC.get("none").valueOrNull().isPresent());
		assertTrue(DOC.getOrAbsent("none").isPresent());
		assertTrue(DOC.get("size").valueOrNull().isPresent());
		assertTrue(DOC.get("none") instanceof JsonNull);
	}

	@Test
	public void theWrongKindSaysWhichAndWhere() {
		JsonAssertionException e = assertThrows(JsonAssertionException.class, () -> DOC.get("name").toInt());
		assertEquals("$.name", e.getPath());
		assertTrue(e.getMessage().contains("number"), e.getMessage());
		assertTrue(e.getMessage().contains("string"), e.getMessage());
		assertTrue(e.getMessage().contains("line 2, column 10"), e.getMessage());
		e = assertThrows(JsonAssertionException.class, () -> DOC.get("list").element(2).get("x").bool());
		assertEquals("$.list[2].x", e.getPath());
		e = assertThrows(JsonAssertionException.class, () -> DOC.get("a b").string());
		assertEquals("$[\"a b\"]", e.getPath());
		assertThrows(JsonAssertionException.class, () -> DOC.get("size").get("x"));
		assertThrows(JsonAssertionException.class, () -> DOC.get("size").getOrAbsent("x"));
		assertThrows(JsonAssertionException.class, () -> DOC.get("size").element(0));
		assertThrows(JsonAssertionException.class, () -> DOC.get("size").members());
		assertThrows(JsonAssertionException.class, () -> DOC.get("size").elements());
		assertThrows(JsonAssertionException.class, () -> DOC.get("name").toLong());
		assertThrows(JsonAssertionException.class, () -> DOC.get("name").toDouble());
		assertThrows(JsonAssertionException.class, () -> DOC.get("size").string());
		assertThrows(JsonAssertionException.class, () -> DOC.get("none").string());
		assertThrows(JsonAssertionException.class, () -> DOC.get("list").get("x"));
		assertThrows(JsonAssertionException.class, () -> DOC.elements());
	}

	@Test
	public void elementOutOfRange() {
		JsonValue list = DOC.get("list");
		JsonAssertionException e = assertThrows(JsonAssertionException.class, () -> list.element(3));
		assertEquals("$.list", e.getPath());
		assertTrue(e.getMessage().contains("3"), e.getMessage());
		assertThrows(JsonAssertionException.class, () -> list.element(-1));
	}

	@Test
	public void membersKeepTheOrderTheyWereWritten() {
		JsonValue v = Json.parse("{\"z\":1,\"a\":2,\"m\":3,\"b\":4}");
		assertEquals(Arrays.asList("z", "a", "m", "b"), new ArrayList<>(v.members().keySet()));
		assertEquals("{\"z\":1,\"a\":2,\"m\":3,\"b\":4}", v.toString());
	}

	@Test
	public void theCollectionsCannotBeChanged() {
		assertThrows(UnsupportedOperationException.class, () -> DOC.members().clear());
		assertThrows(UnsupportedOperationException.class, () -> DOC.get("list").elements().add(DOC));
		List<JsonValue> l = DOC.get("list").elements();
		assertEquals(3, l.size());
	}

	@Test
	public void theTypesAreTheOnesTheTextSays() {
		assertTrue(Json.parse("{}") instanceof JsonObject);
		assertTrue(Json.parse("[]") instanceof JsonArray);
		assertTrue(Json.parse("\"\"") instanceof JsonString);
		assertTrue(Json.parse("1") instanceof JsonNumber);
		assertTrue(Json.parse("true") instanceof JsonBoolean);
		assertTrue(Json.parse("null") instanceof JsonNull);
	}

	@Test
	public void parsingFromCharsIsTheSame() {
		assertEquals(Json.parse("{\"a\":[1,2]}"), Json.parse("{\"a\":[1,2]}".toCharArray()));
	}

	@Test
	public void equalityIsByContent() {
		assertEquals(Json.parse("{\"a\":[1,\"x\",null,true]}"), Json.parse(" { \"a\" : [ 1 , \"x\" , null , true ] } "));
		assertEquals(Json.parse("{\"a\":[1,\"x\",null,true]}").hashCode(), Json.parse("{\"a\":[1, \"x\", null, true]}").hashCode());
		assertFalse(Json.parse("[1]").equals(Json.parse("[2]")));
		assertFalse(Json.parse("{\"a\":1}").equals(Json.parse("{\"b\":1}")));
		assertFalse(Json.parse("1").equals(Json.parse("1.0")));
		assertFalse(Json.parse("1").equals(Json.parse("\"1\"")));
		assertFalse(Json.parse("true").equals(Json.parse("false")));
	}
}
