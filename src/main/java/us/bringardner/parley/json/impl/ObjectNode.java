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

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import us.bringardner.parley.json.JsonObject;
import us.bringardner.parley.json.JsonValue;

class ObjectNode extends Node implements JsonObject {

	private final Map<String,JsonValue> members = new LinkedHashMap<>();
	private final Map<String,JsonValue> view = Collections.unmodifiableMap(members);

	/** Parser and builder use this; a name already there keeps its place and gets the new value. */
	void put(String name, Node value) {
		members.put(name, value);
	}

	boolean has(String name) {
		return members.containsKey(name);
	}

	@Override
	String kind() {
		return "an object";
	}

	@Override
	public JsonValue get(String name) {
		JsonValue ret = members.get(name);
		if (ret == null) {
			throw fail("There is no member named \""+name+"\"");
		}
		return ret;
	}

	@Override
	public Optional<JsonValue> getOrAbsent(String name) {
		return Optional.ofNullable(members.get(name));
	}

	@Override
	public Map<String,JsonValue> members() {
		return view;
	}

	@Override
	void write(Writer out) {
		out.object(members);
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof ObjectNode && members.equals(((ObjectNode) o).members);
	}

	@Override
	public int hashCode() {
		return members.hashCode();
	}
}
