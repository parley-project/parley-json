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
package us.bringardner.parley.json.impl;

import java.util.Objects;

import us.bringardner.parley.json.JsonArray;
import us.bringardner.parley.json.JsonArrayBuilder;
import us.bringardner.parley.json.JsonBoolean;
import us.bringardner.parley.json.JsonLimits;
import us.bringardner.parley.json.JsonNull;
import us.bringardner.parley.json.JsonNumber;
import us.bringardner.parley.json.JsonObject;
import us.bringardner.parley.json.JsonObjectBuilder;
import us.bringardner.parley.json.JsonString;
import us.bringardner.parley.json.JsonValue;
import us.bringardner.parley.json.spi.JsonProvider;

/**
 * Parley's own implementation of the JSON API. It is found by the API through ServiceLoader.
 */
public class ParleyJsonProvider implements JsonProvider {

	private static final NullNode NULL = new NullNode();

	@Override
	public JsonValue parse(String text, JsonLimits limits) {
		return Parser.parse(text, limits);
	}

	@Override
	public JsonObjectBuilder objectBuilder() {
		return new ObjectBuilder();
	}

	@Override
	public JsonArrayBuilder arrayBuilder() {
		return new ArrayBuilder();
	}

	@Override
	public JsonString ofString(String value) {
		return new StringNode(Objects.requireNonNull(value, "value"));
	}

	@Override
	public JsonNumber ofLong(long value) {
		return new NumberNode(Long.toString(value));
	}

	@Override
	public JsonNumber ofDouble(double value) {
		if (Double.isNaN(value) || Double.isInfinite(value)) {
			throw new IllegalArgumentException("JSON has no representation for "+value);
		}
		return new NumberNode(Double.toString(value));
	}

	@Override
	public JsonBoolean ofBoolean(boolean value) {
		return new BooleanNode(value);
	}

	@Override
	public JsonNull ofNull() {
		return NULL;
	}

	@Override
	public String toDisplayString(JsonValue value, int indent) {
		return Writer.display(Objects.requireNonNull(value, "value"), indent);
	}

	@Override
	public String quote(String text) {
		return Writer.quote(Objects.requireNonNull(text, "text"));
	}

	private static Node own(JsonValue v) {
		Objects.requireNonNull(v, "value");
		if (!(v instanceof Node)) {
			throw new IllegalArgumentException("Not a value made by this implementation: "+v.getClass().getName());
		}
		return (Node) v;
	}

	private class ObjectBuilder implements JsonObjectBuilder {
		private final ObjectNode node = new ObjectNode();

		@Override
		public JsonObjectBuilder put(String name, JsonValue value) {
			node.put(Objects.requireNonNull(name, "name"), own(value));
			return this;
		}

		@Override
		public JsonObjectBuilder put(String name, String value) {
			return put(name, ofString(value));
		}

		@Override
		public JsonObjectBuilder put(String name, long value) {
			return put(name, ofLong(value));
		}

		@Override
		public JsonObjectBuilder put(String name, double value) {
			return put(name, ofDouble(value));
		}

		@Override
		public JsonObjectBuilder put(String name, boolean value) {
			return put(name, ofBoolean(value));
		}

		@Override
		public JsonObjectBuilder putNull(String name) {
			return put(name, ofNull());
		}

		@Override
		public JsonObject build() {
			return node;
		}
	}

	private class ArrayBuilder implements JsonArrayBuilder {
		private final ArrayNode node = new ArrayNode();

		@Override
		public JsonArrayBuilder add(JsonValue value) {
			node.add(own(value));
			return this;
		}

		@Override
		public JsonArrayBuilder add(String value) {
			return add(ofString(value));
		}

		@Override
		public JsonArrayBuilder add(long value) {
			return add(ofLong(value));
		}

		@Override
		public JsonArrayBuilder add(double value) {
			return add(ofDouble(value));
		}

		@Override
		public JsonArrayBuilder add(boolean value) {
			return add(ofBoolean(value));
		}

		@Override
		public JsonArrayBuilder addNull() {
			return add(ofNull());
		}

		@Override
		public JsonArray build() {
			return node;
		}
	}
}
