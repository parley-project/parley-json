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

import us.bringardner.parley.json.JsonBoolean;

class BooleanNode extends Node implements JsonBoolean {

	private final boolean value;

	BooleanNode(boolean value) {
		this.value = value;
	}

	@Override
	String kind() {
		return "a boolean";
	}

	@Override
	public boolean bool() {
		return value;
	}

	@Override
	void write(Writer out) {
		out.raw(value ? "true" : "false");
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof BooleanNode && value == ((BooleanNode) o).value;
	}

	@Override
	public int hashCode() {
		return Boolean.hashCode(value);
	}
}
