/*
 * Copyright 2012-present the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.springframework.boot.autoconfigure.security;

import org.springframework.util.Assert;

/**
 * Utility class used to build a normalized pattern based on a user supplied path.
 *
 * @author Phillip Webb
 * @author Andy Wilkinson
 * @since 3.5.16.1
 */
public final class PathPattern {

	private final String normalizedPath;

	private PathPattern(String normalizedPath) {
		this.normalizedPath = normalizedPath;
	}

	/**
	 * Return a string containing the path pattern with a trailing slash.
	 * @return the pattern string
	 */
	public String withTrailingSlash() {
		return withoutTrailingSlash() + "/";
	}

	/**
	 * Return a string containing the path pattern without a trailing slash.
	 * @return the pattern string
	 */
	public String withoutTrailingSlash() {
		return this.normalizedPath;
	}

	@Override
	public String toString() {
		return this.normalizedPath;
	}

	public static PathPattern of(String path) {
		Assert.hasText(path, "'path' must not be empty");
		String normalizedPath = path;
		while (normalizedPath.endsWith("/")) {
			normalizedPath = normalizedPath.substring(0, normalizedPath.length() - 1);
		}
		return new PathPattern(normalizedPath);
	}

}
