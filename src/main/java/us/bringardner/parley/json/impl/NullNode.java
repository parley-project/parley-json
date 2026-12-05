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

import java.util.Optional;

import us.bringardner.parley.json.JsonNull;
import us.bringardner.parley.json.JsonValue;

class NullNode extends Node implements JsonNull {

	@Override
	String kind() {
		return "null";
	}

	@Override
	public Optional<JsonValue> valueOrNull() {
		return Optional.empty();
	}

	@Override
	void write(Writer out) {
		out.raw("null");
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof NullNode;
	}

	@Override
	public int hashCode() {
		return 0;
	}
}
