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

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import us.bringardner.parley.json.spi.JsonProvider;

/**
 * A provider for the tests of the API, which has none of its own: parse gives a value that remembers the text and
 * limits it was given, and a number value converts as its text says.
 */
public class StubProvider implements JsonProvider {

	/** The texts parse was given, in order. */
	public static final List<String> TEXTS = new ArrayList<>();
	/** The limits parse was given, in order. */
	public static final List<JsonLimits> LIMITS = new ArrayList<>();

	public static void clear() {
		TEXTS.clear();
		LIMITS.clear();
	}

	/** A value of the interface that answers toString with the text and the conversions as the text says. */
	public static <T extends JsonValue> T value(Class<T> type, String text) {
		InvocationHandler handler = (proxy, method, args) -> {
			switch (method.getName()) {
			case "toString": return text;
			case "hashCode": return text.hashCode();
			case "equals": return proxy == args[0];
			case "toInt": return convert(text, "int", () -> new BigDecimal(text).intValueExact());
			case "toLong": return convert(text, "long", () -> new BigDecimal(text).longValueExact());
			case "toDouble": return convert(text, "double", () -> {
				double d = Double.parseDouble(text);
				if( Double.isInfinite(d)) {
					throw new ArithmeticException();
				}
				return d;
			});
			default: throw new UnsupportedOperationException(method.getName());
			}
		};
		return type.cast(Proxy.newProxyInstance(StubProvider.class.getClassLoader(), new Class<?>[] {type}, handler));
	}

	private interface Conversion {
		Object get();
	}

	private static Object convert(String text, String what, Conversion c) {
		try {
			return c.get();
		} catch (RuntimeException e) {
			throw new JsonAssertionException("Not exactly "+what+": "+text, "$", 0, 0);
		}
	}

	@Override
	public JsonValue parse(String text, JsonLimits limits) {
		TEXTS.add(text);
		LIMITS.add(limits);
		return value(JsonValue.class, text);
	}

	@Override
	public JsonObjectBuilder objectBuilder() {
		throw new UnsupportedOperationException();
	}

	@Override
	public JsonArrayBuilder arrayBuilder() {
		throw new UnsupportedOperationException();
	}

	@Override
	public JsonString ofString(String v) {
		return value(JsonString.class, quote(v));
	}

	@Override
	public JsonNumber ofLong(long v) {
		return value(JsonNumber.class, Long.toString(v));
	}

	@Override
	public JsonNumber ofDouble(double v) {
		return value(JsonNumber.class, Double.toString(v));
	}

	@Override
	public JsonBoolean ofBoolean(boolean v) {
		return value(JsonBoolean.class, Boolean.toString(v));
	}

	@Override
	public JsonNull ofNull() {
		return value(JsonNull.class, "null");
	}

	@Override
	public String toDisplayString(JsonValue value, int indent) {
		if( indent < 0 ) {
			throw new IllegalArgumentException("indent");
		}
		return "display:"+indent+":"+value;
	}

	@Override
	public String quote(String text) {
		return "\""+text+"\"";
	}
}
