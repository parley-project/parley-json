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

import java.util.List;
import java.util.Map;
import java.util.Optional;

import us.bringardner.parley.json.JsonAssertionException;
import us.bringardner.parley.json.JsonValue;

/**
 * Base of every value this implementation makes. A value read by the parser knows its parent and where it
 * was in the text, so a failed read can say where it is. Reading the wrong kind of value fails with a
 * {@link JsonAssertionException}.
 */
abstract class Node implements JsonValue {

	private Node parent;
	private String name;
	private int index = -1;
	private int line;
	private int column;

	/** Called by the parser once it knows where the value starts. */
	void locate(int line, int column) {
		this.line = line;
		this.column = column;
	}

	void attach(Node parent, String name, int index) {
		this.parent = parent;
		this.name = name;
		this.index = index;
	}

	int getLine() {
		return line;
	}

	int getColumn() {
		return column;
	}

	/** What kind of value this is, for messages. */
	abstract String kind();

	String path() {
		StringBuilder ret = new StringBuilder();
		path(ret);
		return ret.toString();
	}

	private void path(StringBuilder to) {
		if (parent == null) {
			to.append('$');
			return;
		}
		parent.path(to);
		if (name != null) {
			if (isSimple(name)) {
				to.append('.').append(name);
			} else {
				to.append("[\"").append(name.replace("\\", "\\\\").replace("\"", "\\\"")).append("\"]");
			}
		} else {
			to.append('[').append(index).append(']');
		}
	}

	private static boolean isSimple(String s) {
		if (s.isEmpty()) {
			return false;
		}
		for(int i=0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (!(c == '_' || (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9'))) {
				return false;
			}
		}
		return true;
	}

	JsonAssertionException fail(String message) {
		return new JsonAssertionException(message, path(), line, column);
	}

	private JsonAssertionException wrong(String wanted) {
		return fail("Expected "+wanted+" but found "+kind());
	}

	@Override
	public JsonValue get(String name) {
		throw wrong("an object");
	}

	@Override
	public Optional<JsonValue> getOrAbsent(String name) {
		throw wrong("an object");
	}

	@Override
	public JsonValue element(int index) {
		throw wrong("an array");
	}

	@Override
	public Optional<JsonValue> valueOrNull() {
		return Optional.of(this);
	}

	@Override
	public String string() {
		throw wrong("a string");
	}

	@Override
	public int toInt() {
		throw wrong("a number");
	}

	@Override
	public long toLong() {
		throw wrong("a number");
	}

	@Override
	public double toDouble() {
		throw wrong("a number");
	}

	@Override
	public boolean bool() {
		throw wrong("a boolean");
	}

	@Override
	public Map<String,JsonValue> members() {
		throw wrong("an object");
	}

	@Override
	public List<JsonValue> elements() {
		throw wrong("an array");
	}

	/** Writes this value as compact JSON. */
	abstract void write(Writer out);

	@Override
	public String toString() {
		return Writer.compact(this);
	}
}
