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

import us.bringardner.parley.json.JsonLimits;
import us.bringardner.parley.json.JsonParseException;

/**
 * A strict RFC 8259 parser. Duplicate member names, nesting beyond the limit and numbers longer than
 * the limit are errors. Whitespace is only space, tab, line feed and carriage return. A lone surrogate
 * escape is accepted (the RFC allows it).
 */
class Parser {

	private final String text;
	private final int length;
	private final int maxDepth;
	private final int maxNumberLength;
	private int pos;
	private int line = 1;
	private int lineStart;

	Parser(String text, JsonLimits limits) {
		this.text = text;
		this.length = text.length();
		this.maxDepth = limits.getMaxDepth();
		this.maxNumberLength = limits.getMaxNumberLength();
	}

	static Node parse(String text, JsonLimits limits) {
		if (text == null || limits == null) {
			throw new NullPointerException();
		}
		return new Parser(text, limits).run();
	}

	private Node run() {
		try {
			skipSpace();
			Node ret = value(0);
			skipSpace();
			if (pos < length) {
				throw error("Unexpected "+describe()+" after the value");
			}
			return ret;
		} catch (StackOverflowError e) {
			throw error("Nesting is too deep for the stack");
		}
	}

	private JsonParseException error(String message) {
		return new JsonParseException(message, pos, line, pos-lineStart+1);
	}

	private String describe() {
		if (pos >= length) {
			return "end of input";
		}
		char c = text.charAt(pos);
		if (c < 0x20 || c == 0x7f) {
			return "character U+"+String.format("%04X", (int) c);
		}
		return "'"+c+"'";
	}

	private void skipSpace() {
		while (pos < length) {
			char c = text.charAt(pos);
			if (c == '\n') {
				pos++;
				line++;
				lineStart = pos;
			} else if (c == ' ' || c == '\t' || c == '\r') {
				pos++;
			} else {
				return;
			}
		}
	}

	private <T extends Node> T at(T node, int startLine, int startColumn) {
		node.locate(startLine, startColumn);
		return node;
	}

	private Node value(int depth) {
		if (pos >= length) {
			throw error("Unexpected end of input, a value was expected");
		}
		int startLine = line;
		int startColumn = pos-lineStart+1;
		char c = text.charAt(pos);
		switch (c) {
		case '{':
			return at(object(depth+1), startLine, startColumn);
		case '[':
			return at(array(depth+1), startLine, startColumn);
		case '"':
			return at(new StringNode(string()), startLine, startColumn);
		case 't':
			literal("true");
			return at(new BooleanNode(true), startLine, startColumn);
		case 'f':
			literal("false");
			return at(new BooleanNode(false), startLine, startColumn);
		case 'n':
			literal("null");
			return at(new NullNode(), startLine, startColumn);
		default:
			if (c == '-' || (c >= '0' && c <= '9')) {
				return at(number(), startLine, startColumn);
			}
			throw error("Unexpected "+describe()+", a value was expected");
		}
	}

	private void literal(String word) {
		if (!text.startsWith(word, pos)) {
			throw error("Unexpected "+describe()+", a value was expected");
		}
		pos += word.length();
		// "truex" is not a literal followed by something else; the generic error is clearer here
		if (pos < length && Character.isLetterOrDigit(text.charAt(pos))) {
			throw error("Unexpected "+describe()+" after "+word);
		}
	}

	private ObjectNode object(int depth) {
		if (depth > maxDepth) {
			throw error("Nesting is deeper than the limit of "+maxDepth);
		}
		ObjectNode ret = new ObjectNode();
		pos++;
		skipSpace();
		if (pos < length && text.charAt(pos) == '}') {
			pos++;
			return ret;
		}
		while (true) {
			if (pos >= length || text.charAt(pos) != '"') {
				throw error("Unexpected "+describe()+", a member name was expected");
			}
			int nameLine = line;
			int nameColumn = pos-lineStart+1;
			int namePos = pos;
			String name = string();
			if (ret.has(name)) {
				throw new JsonParseException("Duplicate member name \""+name+"\"", namePos, nameLine, nameColumn);
			}
			skipSpace();
			if (pos >= length || text.charAt(pos) != ':') {
				throw error("Unexpected "+describe()+", ':' was expected");
			}
			pos++;
			skipSpace();
			Node child = value(depth);
			child.attach(ret, name, -1);
			ret.put(name, child);
			skipSpace();
			if (pos >= length) {
				throw error("Unexpected end of input, ',' or '}' was expected");
			}
			char c = text.charAt(pos);
			if (c == ',') {
				pos++;
				skipSpace();
			} else if (c == '}') {
				pos++;
				return ret;
			} else {
				throw error("Unexpected "+describe()+", ',' or '}' was expected");
			}
		}
	}

	private ArrayNode array(int depth) {
		if (depth > maxDepth) {
			throw error("Nesting is deeper than the limit of "+maxDepth);
		}
		ArrayNode ret = new ArrayNode();
		pos++;
		skipSpace();
		if (pos < length && text.charAt(pos) == ']') {
			pos++;
			return ret;
		}
		while (true) {
			Node child = value(depth);
			child.attach(ret, null, ret.size());
			ret.add(child);
			skipSpace();
			if (pos >= length) {
				throw error("Unexpected end of input, ',' or ']' was expected");
			}
			char c = text.charAt(pos);
			if (c == ',') {
				pos++;
				skipSpace();
			} else if (c == ']') {
				pos++;
				return ret;
			} else {
				throw error("Unexpected "+describe()+", ',' or ']' was expected");
			}
		}
	}

	private String string() {
		pos++; // the opening quote
		StringBuilder sb = null;
		int runStart = pos;
		while (true) {
			if (pos >= length) {
				throw error("Unexpected end of input in a string");
			}
			char c = text.charAt(pos);
			if (c == '"') {
				String ret;
				if (sb == null) {
					ret = text.substring(runStart, pos);
				} else {
					ret = sb.append(text, runStart, pos).toString();
				}
				pos++;
				return ret;
			}
			if (c < 0x20) {
				throw error("Unescaped control character U+"+String.format("%04X", (int) c)+" in a string");
			}
			if (c == '\\') {
				if (sb == null) {
					sb = new StringBuilder();
				}
				sb.append(text, runStart, pos);
				pos++;
				if (pos >= length) {
					throw error("Unexpected end of input in a string");
				}
				char e = text.charAt(pos);
				switch (e) {
				case '"': sb.append('"'); break;
				case '\\': sb.append('\\'); break;
				case '/': sb.append('/'); break;
				case 'b': sb.append('\b'); break;
				case 'f': sb.append('\f'); break;
				case 'n': sb.append('\n'); break;
				case 'r': sb.append('\r'); break;
				case 't': sb.append('\t'); break;
				case 'u':
					int v = 0;
					for(int i=1; i <= 4; i++) {
						int d = pos+i < length ? Character.digit(text.charAt(pos+i), 16) : -1;
						if (d < 0 || text.charAt(pos+i) > 'f') {
							pos += i;
							throw error("Unexpected "+describe()+", a hex digit was expected in \\u");
						}
						v = v*16+d;
					}
					sb.append((char) v);
					pos += 4;
					break;
				default:
					throw error("Unexpected "+describe()+" after a backslash");
				}
				pos++;
				runStart = pos;
			} else {
				pos++;
			}
		}
	}

	private Node number() {
		int start = pos;
		if (text.charAt(pos) == '-') {
			pos++;
		}
		if (pos >= length) {
			throw error("Unexpected end of input in a number");
		}
		char c = text.charAt(pos);
		if (c == '0') {
			pos++;
		} else if (c >= '1' && c <= '9') {
			digits();
		} else {
			throw error("Unexpected "+describe()+", a digit was expected");
		}
		if (pos < length && text.charAt(pos) == '.') {
			pos++;
			requireDigits();
		}
		if (pos < length && (text.charAt(pos) == 'e' || text.charAt(pos) == 'E')) {
			pos++;
			if (pos < length && (text.charAt(pos) == '+' || text.charAt(pos) == '-')) {
				pos++;
			}
			requireDigits();
		}
		if (pos-start > maxNumberLength) {
			pos = start;
			throw error("The number is longer than the limit of "+maxNumberLength+" characters");
		}
		// "01" and "1.5.2" and "-" followed by letters all end here as an error on what follows
		if (pos < length) {
			char n = text.charAt(pos);
			if (n >= '0' && n <= '9') {
				throw error("Unexpected "+describe()+", a leading zero is not allowed");
			}
		}
		return new NumberNode(text.substring(start, pos));
	}

	private void digits() {
		while (pos < length && text.charAt(pos) >= '0' && text.charAt(pos) <= '9') {
			pos++;
		}
	}

	private void requireDigits() {
		if (pos >= length) {
			throw error("Unexpected end of input in a number");
		}
		char c = text.charAt(pos);
		if (c < '0' || c > '9') {
			throw error("Unexpected "+describe()+", a digit was expected");
		}
		digits();
	}
}
