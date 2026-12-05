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

import java.math.BigDecimal;

import us.bringardner.parley.json.JsonNumber;

/**
 * A number keeps the exact text it was read from; conversions work from that text.
 */
class NumberNode extends Node implements JsonNumber {

	private final String text;

	NumberNode(String text) {
		this.text = text;
	}

	@Override
	String kind() {
		return "a number";
	}

	private BigDecimal exact(String type) {
		try {
			return new BigDecimal(text);
		} catch (NumberFormatException e) {
			throw fail("The number "+text+" cannot be read as "+type);
		}
	}

	@Override
	public int toInt() {
		BigDecimal d = exact("an int");
		try {
			return d.intValueExact();
		} catch (ArithmeticException e) {
			throw fail("The number "+text+" is not exactly an int");
		}
	}

	@Override
	public long toLong() {
		BigDecimal d = exact("a long");
		try {
			return d.longValueExact();
		} catch (ArithmeticException e) {
			throw fail("The number "+text+" is not exactly a long");
		}
	}

	@Override
	public double toDouble() {
		double ret = Double.parseDouble(text);
		if (Double.isInfinite(ret)) {
			throw fail("The number "+text+" is too large for a double");
		}
		return ret;
	}

	@Override
	void write(Writer out) {
		out.raw(text);
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof NumberNode && text.equals(((NumberNode) o).text);
	}

	@Override
	public int hashCode() {
		return text.hashCode();
	}
}
