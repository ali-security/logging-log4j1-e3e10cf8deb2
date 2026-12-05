/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 * 
 *      http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.log4j.nt;

import java.io.File;
import java.io.IOException;
import java.util.StringTokenizer;

import junit.framework.TestCase;
import org.apache.log4j.LogManager;


/**
 * NTEventLogAppender tests.
 *
 * @author Curt Arnold
 */
public class NTEventLogAppenderTest extends TestCase {

  private static final String APPENDER_CLASS_NAME = "org.apache.log4j.nt.NTEventLogAppender";

  private String originalDllPath;

  public void setUp() throws ClassNotFoundException {
    originalDllPath = System.getProperty(NTEventLogAppender.DLL_PATH_PROPERTY);
    initializeAppenderClass();
    System.clearProperty(NTEventLogAppender.DLL_PATH_PROPERTY);
  }

  public void tearDown() {
    if (originalDllPath != null) {
      System.setProperty(NTEventLogAppender.DLL_PATH_PROPERTY, originalDllPath);
    } else {
      System.clearProperty(NTEventLogAppender.DLL_PATH_PROPERTY);
    }
    LogManager.shutdown();
  }

  /**
   * Returns the JVM's own "java" native library, which exists on every
   * platform, or null if it cannot be located.
   */
  private static File findJavaNativeLibrary() {
    String bootLibraryPath = System.getProperty("sun.boot.library.path");
    if (bootLibraryPath == null) {
      return null;
    }
    String libraryName = System.mapLibraryName("java");
    StringTokenizer dirs = new StringTokenizer(bootLibraryPath, File.pathSeparator);
    while (dirs.hasMoreTokens()) {
      File candidate = new File(dirs.nextToken(), libraryName).getAbsoluteFile();
      if (candidate.isFile()) {
        return candidate;
      }
    }
    return null;
  }

  /**
   * NTEventLogAppender's static initializer loads its native library.
   * Initialize the class with the DLL path property naming an existing
   * absolute library, so that no NTEventLogAppender DLL has to be found
   * on the library search path.
   */
  private static void initializeAppenderClass() throws ClassNotFoundException {
    File library = findJavaNativeLibrary();
    if (library != null) {
      System.setProperty(NTEventLogAppender.DLL_PATH_PROPERTY, library.getAbsolutePath());
    }
    Class.forName(APPENDER_CLASS_NAME);
  }

  /**
   * The native library must be loaded from the absolute path configured in
   * the DLL path property rather than looked up on PATH or java.library.path,
   * where a planted DLL could be picked up. setUp initialized the class with
   * the property naming the JVM's own native library; no NTEventLogAppender
   * library is on the search path outside Windows, so the class only
   * initializes when the configured absolute path was loaded.
   */
  public void testStaticInitializerLoadsConfiguredAbsolutePath() throws ClassNotFoundException {
    assertNotNull(findJavaNativeLibrary());
    assertEquals(APPENDER_CLASS_NAME, Class.forName(APPENDER_CLASS_NAME).getName());
  }

  /**
   * When the system property is not set, resolveConfiguredDllPath should return null.
   */
  public void testResolveConfiguredDllPath_notSet() {
    System.clearProperty(NTEventLogAppender.DLL_PATH_PROPERTY);
    assertNull(NTEventLogAppender.resolveConfiguredDllPath());
  }

  /**
   * When the system property is an empty string, resolveConfiguredDllPath should return null.
   */
  public void testResolveConfiguredDllPath_emptyString() {
    System.setProperty(NTEventLogAppender.DLL_PATH_PROPERTY, "");
    assertNull(NTEventLogAppender.resolveConfiguredDllPath());
  }

  /**
   * When the system property is whitespace only, resolveConfiguredDllPath should return null.
   */
  public void testResolveConfiguredDllPath_whitespaceOnly() {
    System.setProperty(NTEventLogAppender.DLL_PATH_PROPERTY, "   ");
    assertNull(NTEventLogAppender.resolveConfiguredDllPath());
  }

  /**
   * When the system property is a relative path, resolveConfiguredDllPath should return null.
   */
  public void testResolveConfiguredDllPath_relativePath() {
    System.setProperty(NTEventLogAppender.DLL_PATH_PROPERTY, "relative/path/NTEventLogAppender.dll");
    assertNull(NTEventLogAppender.resolveConfiguredDllPath());
  }

  /**
   * When the system property is an absolute path to a file that does not exist,
   * resolveConfiguredDllPath should return null.
   */
  public void testResolveConfiguredDllPath_absoluteButMissing() {
    String missingPath = new File(System.getProperty("java.io.tmpdir"), "no_such_NTEventLogAppender.dll")
        .getAbsolutePath();
    System.setProperty(NTEventLogAppender.DLL_PATH_PROPERTY, missingPath);
    assertNull(NTEventLogAppender.resolveConfiguredDllPath());
  }

  /**
   * When the system property is an absolute path to an existing file,
   * resolveConfiguredDllPath should return that absolute path.
   */
  public void testResolveConfiguredDllPath_absoluteAndExists() throws IOException {
    File tempFile = File.createTempFile("NTEventLogAppender", ".dll");
    tempFile.deleteOnExit();
    try {
      String absolutePath = tempFile.getAbsolutePath();
      System.setProperty(NTEventLogAppender.DLL_PATH_PROPERTY, absolutePath);
      String result = NTEventLogAppender.resolveConfiguredDllPath();
      assertNotNull(result);
      assertEquals(absolutePath, result);
    } finally {
      tempFile.delete();
    }
  }
}
