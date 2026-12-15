/*
 * Copyright (C) 2014-2026 Philip Helger (www.helger.com)
 * philip[at]helger[dot]com
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.helger.peppol.servlet;

import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;

import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.bridge.SLF4JBridgeHandler;

import com.helger.base.debug.GlobalDebug;
import com.helger.commons.vendor.VendorInfo;
import com.helger.dns.config.DNSConfig;
import com.helger.httpclient.HttpDebugger;
import com.helger.peppol.api.ajax.CPeppolSharedAjax;
import com.helger.peppol.app.AppInternalErrorHandler;
import com.helger.peppol.app.AppSecurity;
import com.helger.peppol.app.CPPApp;
import com.helger.peppol.app.ajax.CAjax;
import com.helger.peppol.app.mgr.PPMetaManager;
import com.helger.peppol.pub.MenuPublic;
import com.helger.peppol.rest.PPAPI;
import com.helger.peppol.secure.MenuSecure;
import com.helger.peppol.sharedui.SharedUIHelper;
import com.helger.peppol.sharedui.config.SharedUIConfig;
import com.helger.peppol.ui.AppCommonUI;
import com.helger.peppol.ui.types.PeppolUITypes;
import com.helger.peppol.ui.types.mgr.PhotonPeppolMetaManager;
import com.helger.peppol.validate.VESRegistry;
import com.helger.photon.ajax.IAjaxRegistry;
import com.helger.photon.api.IAPIRegistry;
import com.helger.photon.bootstrap5.servlet.WebAppListenerBootstrap;
import com.helger.photon.core.appid.CApplicationID;
import com.helger.photon.core.appid.PhotonGlobalState;
import com.helger.photon.core.locale.ILocaleManager;
import com.helger.photon.core.menu.MenuTree;
import com.helger.security.revocation.CertificateRevocationCheckerDefaults;
import com.helger.xservlet.requesttrack.RequestTrackerSettings;

import jakarta.servlet.ServletContext;

/**
 * This listener is invoked during the servlet initialization. This is basically a
 * ServletContextListener.
 *
 * @author Philip Helger
 */
public final class AppWebAppListener extends WebAppListenerBootstrap
{
  private static final Logger LOGGER = LoggerFactory.getLogger (AppWebAppListener.class);

  @Override
  protected String getInitParameterDebug (@NonNull final ServletContext aSC)
  {
    return SharedUIConfig.getGlobalDebug ();
  }

  @Override
  protected String getInitParameterProduction (@NonNull final ServletContext aSC)
  {
    return SharedUIConfig.getGlobalProduction ();
  }

  @Override
  protected String getDataPath (@NonNull final ServletContext aSC)
  {
    return SharedUIConfig.getDataPath ();
  }

  @Override
  protected boolean shouldCheckFileAccess (@NonNull final ServletContext aSC)
  {
    return SharedUIConfig.isCheckFileAccess ();
  }

  @Override
  protected void initGlobalSettings ()
  {
    // Disable DNS caching
    DNSConfig.setDNSCacheTime (0);
    HttpDebugger.setEnabled (false);

    // JUL to SLF4J
    SLF4JBridgeHandler.removeHandlersForRootLogger ();
    SLF4JBridgeHandler.install ();

    VendorInfo.setVendorName ("Philip Helger");
    VendorInfo.setVendorURL ("http://www.helger.com");
    VendorInfo.setVendorEmail ("philip@helger.com");
    VendorInfo.setVendorLocation ("Vienna, Austria");
    VendorInfo.setInceptionYear (2014);

    if (GlobalDebug.isProductionMode ())
    {
      // Creates too many errors
      RequestTrackerSettings.setLongRunningRequestsCheckEnabled (false);
      RequestTrackerSettings.setParallelRunningRequestsCheckEnabled (false);
      // Default is 60
      RequestTrackerSettings.setParallelRunningRequestBarrier (80);
    }
    else
    {
      RequestTrackerSettings.setLongRunningRequestsCheckEnabled (false);
      RequestTrackerSettings.setParallelRunningRequestsCheckEnabled (false);
    }

    // Allow soft fails for OCSP checks to identify the source of the error
    // The default soft fail handler already logs stuff out
    CertificateRevocationCheckerDefaults.setAllowSoftFail (true);
    // Default in peppol-commons became CRL_BEFORE_OCSP

    SharedUIHelper.setApplicationName ("Peppol Practical");

    if (false)
      try
      {
        final URL url = URI.create ("http://www.orf.at").toURL ();
        final HttpURLConnection con = (HttpURLConnection) url.openConnection ();
        // On server: sun.net.www.protocol.http.HttpURLConnection
        LOGGER.info ("!!! URL Connection of type " + con.getClass ().getName ());
      }
      catch (final Exception ex)
      {}
  }

  @Override
  protected void initLocales (@NonNull final ILocaleManager aLocaleMgr)
  {
    aLocaleMgr.registerLocale (PeppolUITypes.LOCALE_DE);
    aLocaleMgr.registerLocale (PeppolUITypes.LOCALE_EN);
    aLocaleMgr.setDefaultLocale (CPPApp.DEFAULT_LOCALE);
  }

  @Override
  protected void initAjax (@NonNull final IAjaxRegistry aAjaxRegistry)
  {
    aAjaxRegistry.registerFunction (CPeppolSharedAjax.DATATABLES);
    aAjaxRegistry.registerFunction (CPeppolSharedAjax.DATATABLES_I18N);
    aAjaxRegistry.registerFunction (CAjax.LOGIN);
    aAjaxRegistry.registerFunction (CAjax.UPDATE_MENU_VIEW_PUB);
    aAjaxRegistry.registerFunction (CAjax.UPDATE_MENU_VIEW_SEC);
    aAjaxRegistry.registerFunction (CAjax.COMMENT_ADD);
    aAjaxRegistry.registerFunction (CAjax.COMMENT_CREATE_THREAD);
    aAjaxRegistry.registerFunction (CAjax.COMMENT_DELETE);
    aAjaxRegistry.registerFunction (CAjax.COMMENT_SHOW_INPUT);
  }

  @Override
  protected void initAPI (@NonNull final IAPIRegistry aAPIRegistry)
  {
    PPAPI.init (aAPIRegistry);
  }

  @Override
  protected void initMenu ()
  {
    // Create all menu items
    {
      final MenuTree aMenuTree = new MenuTree ();
      MenuPublic.init (aMenuTree);
      PhotonGlobalState.state (CApplicationID.APP_ID_PUBLIC).setMenuTree (aMenuTree);
    }
    {
      final MenuTree aMenuTree = new MenuTree ();
      MenuSecure.init (aMenuTree);
      PhotonGlobalState.state (CApplicationID.APP_ID_SECURE).setMenuTree (aMenuTree);
    }
  }

  @Override
  protected void initSecurity ()
  {
    // Set all security related stuff
    AppSecurity.init ();
  }

  @Override
  protected void initUI ()
  {
    // UI stuff
    AppCommonUI.init ();
  }

  @Override
  protected void initManagers ()
  {
    // Load managers
    PhotonPeppolMetaManager.getInstance ();
    PPMetaManager.getInstance ();

    // Setup error handler
    AppInternalErrorHandler.doSetup ();
  }

  @Override
  protected void beforeContextDestroyed (@NonNull final ServletContext aSC)
  {
    VESRegistry.cleanupOnShutdown ();
  }
}
