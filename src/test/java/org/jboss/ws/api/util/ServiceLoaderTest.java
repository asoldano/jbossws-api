/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements. See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership. The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.jboss.ws.api.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.Test;

/**
 * Tests for {@link ServiceLoader} covering service resolution, caching, and concurrent access.
 */
public class ServiceLoaderTest
{
   private static final String TEST_SERVICE_PROPERTY = "org.jboss.ws.api.util.TestService";
   private static final String DEFAULT_SERVICE_CLASS = "org.jboss.ws.api.util.DefaultTestService";

   @Test
   public void testLoadFromMetaInfServices()
   {
      Object service = ServiceLoader.loadService(TEST_SERVICE_PROPERTY, null, getClass().getClassLoader());
      assertNotNull("Service loaded via META-INF/services should not be null", service);
      assertTrue("Service should be an instance of TestService", service instanceof TestService);
   }

   @Test
   public void testFallbackToDefaultFactory()
   {
      // Use a property name that has no META-INF/services file and no system property
      Object service = ServiceLoader.loadService("org.jboss.ws.api.util.NoSuchService", DEFAULT_SERVICE_CLASS,
            getClass().getClassLoader());
      assertNotNull("Service should fall back to default factory", service);
      assertTrue("Service should be an instance of DefaultTestService", service instanceof DefaultTestService);
   }

   @Test
   public void testCachingReturnsSameClass()
   {
      ClassLoader cl = getClass().getClassLoader();
      Object first = ServiceLoader.loadService(TEST_SERVICE_PROPERTY, null, cl);
      Object second = ServiceLoader.loadService(TEST_SERVICE_PROPERTY, null, cl);
      assertNotNull(first);
      assertNotNull(second);
      assertEquals("Cached lookups should resolve the same class", first.getClass(), second.getClass());
   }

   @Test
   public void testConcurrentAccess() throws Exception
   {
      final int threadCount = 16;
      final CountDownLatch startLatch = new CountDownLatch(1);
      final CountDownLatch doneLatch = new CountDownLatch(threadCount);
      final List<Throwable> errors = Collections.synchronizedList(new ArrayList<Throwable>());
      final AtomicReference<Class<?>> resolvedClass = new AtomicReference<>();

      for (int i = 0; i < threadCount; i++)
      {
         Thread t = new Thread(new Runnable()
         {
            @Override
            public void run()
            {
               try
               {
                  startLatch.await();
                  Object service = ServiceLoader.loadService(TEST_SERVICE_PROPERTY, null,
                        ServiceLoaderTest.class.getClassLoader());
                  assertNotNull("Concurrent load should not return null", service);
                  // Record the class from the first thread; verify all others match
                  resolvedClass.compareAndSet(null, service.getClass());
                  assertEquals("All threads should resolve the same class",
                        resolvedClass.get(), service.getClass());
               }
               catch (Throwable ex)
               {
                  errors.add(ex);
               }
               finally
               {
                  doneLatch.countDown();
               }
            }
         });
         t.setDaemon(true);
         t.start();
      }

      startLatch.countDown();
      doneLatch.await();

      if (!errors.isEmpty())
      {
         throw new AssertionError("Concurrent access failed with " + errors.size() + " error(s)", errors.get(0));
      }
   }
}
