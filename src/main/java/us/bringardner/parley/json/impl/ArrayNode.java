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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import us.bringardner.parley.json.JsonArray;
import us.bringardner.parley.json.JsonValue;

class ArrayNode extends Node implements JsonArray {

	private final List<JsonValue> elements = new ArrayList<>();
	private final List<JsonValue> view = Collections.unmodifiableList(elements);

	void add(Node value) {
		elements.add(value);
	}

	int size() {
		return elements.size();
	}

	@Override
	String kind() {
		return "an array";
	}

	@Override
	public JsonValue element(int index) {
		if (index < 0 || index >= elements.size()) {
			throw fail("Index "+index+" is outside the array of "+elements.size()+" elements");
		}
		return elements.get(index);
	}

	@Override
	public List<JsonValue> elements() {
		return view;
	}

	@Override
	void write(Writer out) {
		out.array(elements);
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof ArrayNode && elements.equals(((ArrayNode) o).elements);
	}

	@Override
	public int hashCode() {
		return elements.hashCode();
	}
}
