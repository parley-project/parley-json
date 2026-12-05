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

import us.bringardner.parley.json.JsonValue;

/**
 * Writes values as JSON text, compact or indented.
 */
class Writer {

	private static final char[] HEX = "0123456789abcdef".toCharArray();

	private final StringBuilder out = new StringBuilder();
	/** Spaces per level, or a negative number for compact output. */
	private final int indent;
	private int level;

	private Writer(int indent) {
		this.indent = indent;
	}

	static String compact(JsonValue value) {
		Writer w = new Writer(-1);
		w.value(value);
		return w.out.toString();
	}

	static String display(JsonValue value, int indent) {
		Writer w = new Writer(indent);
		w.value(value);
		return w.out.toString();
	}

	static String quote(String text) {
		Writer w = new Writer(-1);
		w.string(text);
		return w.out.toString();
	}

	private void value(JsonValue value) {
		if (!(value instanceof Node)) {
			throw new IllegalArgumentException("Not a value made by this implementation: "+value.getClass().getName());
		}
		((Node) value).write(this);
	}

	void raw(String text) {
		out.append(text);
	}

	private void newLine() {
		if (indent >= 0) {
			out.append('\n');
			for(int i=0, n=level*indent; i < n; i++) {
				out.append(' ');
			}
		}
	}

	void object(Map<String,JsonValue> members) {
		if (members.isEmpty()) {
			out.append("{}");
			return;
		}
		out.append('{');
		level++;
		boolean first = true;
		for(Map.Entry<String,JsonValue> e : members.entrySet()) {
			if (!first) {
				out.append(',');
			}
			first = false;
			newLine();
			string(e.getKey());
			out.append(indent >= 0 ? ": " : ":");
			value(e.getValue());
		}
		level--;
		newLine();
		out.append('}');
	}

	void array(List<JsonValue> elements) {
		if (elements.isEmpty()) {
			out.append("[]");
			return;
		}
		out.append('[');
		level++;
		boolean first = true;
		for(JsonValue v : elements) {
			if (!first) {
				out.append(',');
			}
			first = false;
			newLine();
			value(v);
		}
		level--;
		newLine();
		out.append(']');
	}

	void string(String s) {
		out.append('"');
		for(int i=0, n=s.length(); i < n; i++) {
			char c = s.charAt(i);
			switch (c) {
			case '"': out.append("\\\""); break;
			case '\\': out.append("\\\\"); break;
			case '\b': out.append("\\b"); break;
			case '\f': out.append("\\f"); break;
			case '\n': out.append("\\n"); break;
			case '\r': out.append("\\r"); break;
			case '\t': out.append("\\t"); break;
			default:
				if (c < 0x20 || (Character.isSurrogate(c) && !pairedAt(s, i))) {
					u(c);
				} else {
					out.append(c);
				}
			}
		}
		out.append('"');
	}

	/** True when the surrogate at i belongs to a valid pair (the pair is then written as it is). */
	private static boolean pairedAt(String s, int i) {
		char c = s.charAt(i);
		if (Character.isHighSurrogate(c)) {
			return i+1 < s.length() && Character.isLowSurrogate(s.charAt(i+1));
		}
		return i > 0 && Character.isHighSurrogate(s.charAt(i-1));
	}

	private void u(char c) {
		out.append("\\u").append(HEX[(c >> 12) & 15]).append(HEX[(c >> 8) & 15]).append(HEX[(c >> 4) & 15]).append(HEX[c & 15]);
	}
}
