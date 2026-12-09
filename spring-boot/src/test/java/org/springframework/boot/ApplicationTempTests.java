/*
 * Copyright 2012-2026 the original author or authors.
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

package org.springframework.boot;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;
import java.util.Set;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;

import org.springframework.util.FileSystemUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assume.assumeTrue;

/**
 * Tests for {@link ApplicationTemp}.
 *
 * @author Phillip Webb
 */
public class ApplicationTempTests {

	@Rule
	public ExpectedException thrown = ExpectedException.none();

	private String tmpdir;

	private File tempDirectory;

	@Before
	public void useOwnTempDirectory() throws IOException {
		this.tmpdir = System.getProperty("java.io.tmpdir");
		this.tempDirectory = Files.createTempDirectory("application-temp-tests").toFile();
		System.setProperty("java.io.tmpdir", this.tempDirectory.getAbsolutePath());
	}

	@After
	public void restoreTempDirectory() {
		System.setProperty("java.io.tmpdir", this.tmpdir);
		FileSystemUtils.deleteRecursively(this.tempDirectory);
	}

	@Test
	public void generatesConsistentTemp() throws Exception {
		ApplicationTemp t1 = new ApplicationTemp();
		ApplicationTemp t2 = new ApplicationTemp();
		assertThat(t1.getDir()).isNotNull();
		assertThat(t1.getDir()).isEqualTo(t2.getDir());
	}

	@Test
	public void differentBasedOnUserDir() throws Exception {
		String userDir = System.getProperty("user.dir");
		try {
			File t1 = new ApplicationTemp().getDir();
			System.setProperty("user.dir", "abc");
			File t2 = new ApplicationTemp().getDir();
			assertThat(t1).isNotEqualTo(t2);
		}
		finally {
			System.setProperty("user.dir", userDir);
		}
	}

	@Test
	public void getSubDir() throws Exception {
		ApplicationTemp temp = new ApplicationTemp();
		assertThat(temp.getDir("abc")).isEqualTo(new File(temp.getDir(), "abc"));
	}

	@Test
	public void posixPermissions() throws IOException {
		ApplicationTemp temp = new ApplicationTemp();
		Path path = temp.getDir().toPath();
		FileSystem fileSystem = path.getFileSystem();
		if (fileSystem.supportedFileAttributeViews().contains("posix")) {
			assertDirectoryPermissions(path);
			assertDirectoryPermissions(temp.getDir("sub").toPath());
		}
	}

	@Test
	public void whenDirectoryExistsWithWrongPermissionsGetDirThrows() throws IOException {
		assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"));
		Path path = new ApplicationTemp().getDir().toPath();
		Files.getFileAttributeView(path, PosixFileAttributeView.class)
				.setPermissions(EnumSet.allOf(PosixFilePermission.class));
		this.thrown.expect(IllegalStateException.class);
		this.thrown.expectMessage("does not have the permissions");
		new ApplicationTemp().getDir();
	}

	@Test
	public void whenSymlinkExistsInDirectoryLocationGetDirThrows() throws IOException {
		Path path = new ApplicationTemp().getDir().toPath();
		FileSystemUtils.deleteRecursively(path.toFile());
		Path linkTarget = Files.createTempDirectory(this.tempDirectory.toPath(), "application-temp-tests");
		try {
			Files.createSymbolicLink(path, linkTarget);
		}
		catch (Exception ex) {
			assumeTrue("Symlink creation not supported", false);
		}
		this.thrown.expect(IllegalStateException.class);
		this.thrown.expectMessage("already exists but it is not a directory");
		new ApplicationTemp().getDir();
	}

	private void assertDirectoryPermissions(Path path) throws IOException {
		Set<PosixFilePermission> permissions = Files.getFileAttributeView(path, PosixFileAttributeView.class)
				.readAttributes().permissions();
		assertThat(permissions).containsExactlyInAnyOrder(PosixFilePermission.OWNER_READ,
				PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE);
	}

}
