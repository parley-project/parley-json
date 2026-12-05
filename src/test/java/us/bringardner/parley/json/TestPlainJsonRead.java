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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * PlainJson reads text with the parser of this module.
 */
public class TestPlainJsonRead {

	@Test
	public void objectsKeepOrderAndNumbersGetTheirTypes() throws Exception {
		Object o = PlainJson.parse("{\"z\":1,\"a\":[1.5,2,\"s\",true,false,null,{}],\"n\":-9223372036854775808,\"d\":5.0,\"e\":1e3,\"s\":\"\\u00e9\"}");
		Map<?,?> m = (Map<?,?>) o;
		assertEquals(Arrays.asList("z", "a", "n", "d", "e", "s"), new ArrayList<Object>(m.keySet()));
		assertEquals(Long.valueOf(1), m.get("z"));
		assertEquals(Long.valueOf(Long.MIN_VALUE), m.get("n"));
		assertEquals(Double.valueOf(5.0), m.get("d"));
		assertEquals(Double.valueOf(1000), m.get("e"));
		assertEquals("\u00e9", m.get("s"));
		List<?> a = (List<?>) m.get("a");
		assertEquals(Arrays.asList(1.5, 2L, "s", true, false, null), a.subList(0, 6));
		assertTrue(a.get(6) instanceof Map);
	}

	@Test
	public void scalarsAndNull() throws Exception {
		assertNull(PlainJson.parse("null"));
		assertEquals("x", PlainJson.parse(" \"x\" "));
		assertEquals(Boolean.TRUE, PlainJson.parse("true"));
	}

	@Test
	public void parseObjectWantsAnObject() throws Exception {
		assertEquals(1L, PlainJson.parseObject("{\"a\":1}").get("a"));
		JsonException e = assertThrows(JsonException.class, () -> PlainJson.parseObject("[1]"));
		assertEquals("Not a JSON object", e.getMessage());
		assertThrows(JsonException.class, () -> PlainJson.parseObject("null"));
	}

	@Test
	public void badTextSaysWhere() {
		JsonException e = assertThrows(JsonException.class, () -> PlainJson.parse("{\n \"a\": ?}"));
		assertEquals(2, e.getLine());
		assertEquals(7, e.getColumn());
		assertEquals(8, e.getPosition());
		assertThrows(JsonException.class, () -> PlainJson.parse(""));
		assertThrows(JsonException.class, () -> PlainJson.parse("{\"a\":1,\"a\":2}"));
	}

	@Test
	public void aNumberOutOfRangeIsAnError() {
		JsonException e = assertThrows(JsonException.class, () -> PlainJson.parse("[9223372036854775808]"));
		assertTrue(e.getMessage().contains("out of range"), e.getMessage());
		assertThrows(JsonException.class, () -> PlainJson.parse("1e999"));
		StringBuilder big = new StringBuilder("[");
		for(int i=0; i < 100; i++) {
			big.append('9');
		}
		assertTrue(assertThrows(JsonException.class, () -> PlainJson.parse(big.toString()+"]")).getMessage().length() < 100);
	}

	@Test
	public void whatIsReadWritesBackTheSame() throws Exception {
		String text = "{\"a\":[1,2.5,\"x\\n\\u2028\",true,null,{\"b\":{}}],\"c\":\"\"}";
		assertEquals(text, PlainJson.write(PlainJson.parse(text)));
	}
}
