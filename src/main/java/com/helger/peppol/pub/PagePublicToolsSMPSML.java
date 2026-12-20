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
package com.helger.peppol.pub;

import java.io.InputStream;
import java.net.URL;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateExpiredException;
import java.security.cert.CertificateNotYetValidException;
import java.security.cert.X509Certificate;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Locale;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.helger.annotation.Nonempty;
import com.helger.base.log.LogEscapeHelper;
import com.helger.base.string.StringHelper;
import com.helger.base.url.URLHelper;
import com.helger.cache.regex.RegExHelper;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsList;
import com.helger.datetime.format.PDTFromString;
import com.helger.datetime.format.PDTToString;
import com.helger.datetime.helper.PDTFactory;
import com.helger.html.hc.html.forms.HCEdit;
import com.helger.html.hc.html.forms.HCEditPassword;
import com.helger.html.hc.html.textlevel.HCA;
import com.helger.html.hc.impl.HCNodeList;
import com.helger.html.request.IHCRequestField;
import com.helger.http.security.TrustManagerTrustAll;
import com.helger.peppol.sharedui.page.AbstractAppWebPage;
import com.helger.peppol.sml.ISMLInfo;
import com.helger.peppol.smlclient.BDMSLClient;
import com.helger.peppol.smlclient.ManageServiceMetadataServiceCaller;
import com.helger.peppol.ui.CertificateUI;
import com.helger.peppol.ui.smlconfig.ui.SMLConfigurationSelect;
import com.helger.peppol.ui.types.PeppolUITypes;
import com.helger.peppol.ui.types.mgr.PhotonPeppolMetaManager;
import com.helger.peppol.ui.types.smlconfig.ISMLConfiguration;
import com.helger.peppol.ui.types.smlconfig.ISMLConfigurationManager;
import com.helger.photon.audit.AuditHelper;
import com.helger.photon.bootstrap5.buttongroup.BootstrapButtonToolbar;
import com.helger.photon.bootstrap5.form.BootstrapForm;
import com.helger.photon.bootstrap5.form.BootstrapFormGroup;
import com.helger.photon.bootstrap5.nav.BootstrapTabBox;
import com.helger.photon.bootstrap5.pages.BootstrapWebPageUIHandler;
import com.helger.photon.bootstrap5.uictrls.datetimepicker.BootstrapDateTimePicker;
import com.helger.photon.bootstrap5.uictrls.datetimepicker.EBootstrap5DateTimePickerMode;
import com.helger.photon.bootstrap5.uictrls.ext.BootstrapFileUpload;
import com.helger.photon.bootstrap5.uictrls.ext.BootstrapTechnicalUI;
import com.helger.photon.core.form.FormErrorList;
import com.helger.photon.core.form.RequestField;
import com.helger.photon.uicore.css.CPageParam;
import com.helger.photon.uicore.html.select.HCExtSelect;
import com.helger.photon.uicore.page.WebPageExecutionContext;
import com.helger.photon.uictrls.autosize.HCTextAreaAutosize;
import com.helger.security.certificate.CertificateDecodeHelper;
import com.helger.security.certificate.CertificateHelper;
import com.helger.security.keystore.EKeyStoreType;
import com.helger.security.keystore.IKeyStoreType;
import com.helger.url.SimpleURL;
import com.helger.web.fileupload.IFileItem;
import com.sun.xml.ws.client.ClientTransportException;

public class PagePublicToolsSMPSML extends AbstractAppWebPage
{
  private static final Logger LOGGER = LoggerFactory.getLogger (PagePublicToolsSMPSML.class);

  private static final String FIELD_SML_ID = "sml";
  private static final String FIELD_SMP_ID = "smpid";
  private static final String FIELD_LOGICAL_ADDRESS = "logicaladdr";
  private static final String FIELD_KEYSTORE_TYPE = "keystoretype";
  private static final String FIELD_KEYSTORE_FILE = "keystore";
  private static final String FIELD_KEYSTORE_PW = "keystorepw";
  private static final String FIELD_PM_MIGRATION_DATE = "pmmigdate";
  private static final String FIELD_PM_PUBLIC_CERT = "pmpubkey";

  private static final String HELPTEXT_SMP_ID = "This is the unique ID your SMP will have inside the SML. All continuing operations must use this ID. You can choose this ID yourself but please make sure it only contains characters, numbers and the hyphen character. All uppercase names are appreciated!";
  private static final String HELPTEXT_LOGICAL_ADDRESS = "This must be the fully qualified URL of your SMP. This URL must use a domain name like 'http://smp.example.org' or 'https://smp.example.org' from November 1st, 2025!";
  private static final String HELPTEXT_KEYSTORE_TYPE = "Select the type of keystore your are upload. Old default was JKS, recommended is PKCS12.";
  private static final String HELPTEXT_KEYSTORE_FILE = "A Java key store of the selected type with only your Peppol SMP key is required to perform the action! Remember to use the production keystore when accessing the SML and the pilot keystore when accessing the T-SML! The uploaded key store is used for nothing else than for this selected action and will be discarded afterwards!";
  private static final String HELPTEXT_KEYSTORE_PW = "The password of the JKS key store is required to access the content of the key store! The password is neither logged nor stored anywhere and discarded after opening the keystore.";

  private static final String SUBACTION_SMP_REGISTER = "smpregister";
  private static final String SUBACTION_SMP_UPDATE = "smpupdate";
  private static final String SUBACTION_SMP_DELETE = "smpdelete";
  private static final String SUBACTION_SMP_UPDATE_CERT = "smpupdatecert";

  private static final String SECURITY_PROVIDER = null;

  public PagePublicToolsSMPSML (@NonNull @Nonempty final String sID)
  {
    super (sID, "SMP - SML Tools");
  }

  @Nullable
  private static SSLSocketFactory _loadKeyStoreAndCreateSSLSocketFactory (@Nullable final IKeyStoreType aKeyStoreType,
                                                                          @Nullable final String sSecurityProvider,
                                                                          @Nullable final IFileItem aKeyStoreFile,
                                                                          @Nullable final String sKeyStorePassword,
                                                                          @NonNull final FormErrorList aFormErrors,
                                                                          @NonNull final Locale aDisplayLocale)
  {
    KeyStore aKeyStore = null;
    if (aKeyStoreType == null)
      aFormErrors.addFieldError (FIELD_KEYSTORE_TYPE, "A valid key store type must be selected!");
    else
      if (aKeyStoreFile == null || aKeyStoreFile.getSize () == 0L)
        aFormErrors.addFieldError (FIELD_KEYSTORE_FILE, "A key store file must be selected!");
      else
        if (sKeyStorePassword == null)
        {
          // Empty string is okay
          aFormErrors.addFieldError (FIELD_KEYSTORE_PW, "The key store password is missing!");
        }
        else
        {
          // Try to load the key store
          try (final InputStream aIS = aKeyStoreFile.getInputStream ())
          {
            aKeyStore = StringHelper.isNotEmpty (sSecurityProvider) ? aKeyStoreType.getKeyStore (sSecurityProvider)
                                                                    : aKeyStoreType.getKeyStore ();
            aKeyStore.load (aIS, sKeyStorePassword.toCharArray ());

            // Get all aliases
            final ICommonsList <String> aAllAliases = new CommonsArrayList <> (aKeyStore.aliases ());
            LOGGER.info ("Successfully loaded key store of type " +
                         aKeyStoreType.getID () +
                         " containing " +
                         aAllAliases.size () +
                         " aliases");

            // Check key and certificate count
            final LocalDate aNow = PDTFactory.getCurrentLocalDate ();
            int nKeyCount = 0;
            int nCertificateCount = 0;
            int nInvalidKeyCount = 0;
            for (final String sAlias : aAllAliases)
            {
              final boolean bIsKeyEntry = aKeyStore.isKeyEntry (sAlias);
              final boolean bIsCertificateEntry = aKeyStore.isCertificateEntry (sAlias);
              if (bIsKeyEntry)
                ++nKeyCount;
              if (bIsCertificateEntry)
                ++nCertificateCount;
              LOGGER.info ("  Alias '" +
                           LogEscapeHelper.getEscaped (sAlias) +
                           "'" +
                           (bIsKeyEntry ? " [key entry]" : "") +
                           (bIsCertificateEntry ? " [certificate]" : ""));

              if (bIsKeyEntry)
                try
                {
                  // Read key and check for validity
                  final KeyStore.ProtectionParameter aProtection = new KeyStore.PasswordProtection (sKeyStorePassword.toCharArray ());
                  final KeyStore.Entry aEntry = aKeyStore.getEntry (sAlias, aProtection);
                  if (aEntry instanceof KeyStore.PrivateKeyEntry)
                  {
                    final Certificate aCert = ((KeyStore.PrivateKeyEntry) aEntry).getCertificate ();
                    if (aCert instanceof final X509Certificate aX509Cert)
                    {
                      final LocalDate aNotBefore = PDTFactory.createLocalDate (aX509Cert.getNotBefore ());
                      final LocalDate aNotAfter = PDTFactory.createLocalDate (aX509Cert.getNotAfter ());
                      if (aNow.isBefore (aNotBefore))
                      {
                        final String sMsg = "The key '" +
                                            sAlias +
                                            "' in the keystore is not valid before " +
                                            PDTToString.getAsString (aNotBefore, aDisplayLocale) +
                                            "!";
                        LOGGER.error (LogEscapeHelper.getEscaped (sMsg));
                        aFormErrors.addFieldError (FIELD_KEYSTORE_FILE, sMsg);
                        nInvalidKeyCount++;
                      }
                      if (aNow.isAfter (aNotAfter))
                      {
                        final String sMsg = "The key '" +
                                            sAlias +
                                            "' in the keystore is not valid after " +
                                            PDTToString.getAsString (aNotAfter, aDisplayLocale) +
                                            "!";
                        LOGGER.error (LogEscapeHelper.getEscaped (sMsg));
                        aFormErrors.addFieldError (FIELD_KEYSTORE_FILE, sMsg);
                        nInvalidKeyCount++;
                      }
                    }
                  }
                }
                catch (final Exception ex)
                {
                  // Ignore
                }
            }

            if (nInvalidKeyCount > 0)
            {
              // Error messages are already displayed
              aKeyStore = null;
            }
            else
              if (nKeyCount != 1)
              {
                final String sMsg = "The keystore must contain exactly one key entry but " +
                                    nKeyCount +
                                    " key entries and " +
                                    nCertificateCount +
                                    " certificate entries were found!";
                LOGGER.error (sMsg);
                aFormErrors.addFieldError (FIELD_KEYSTORE_FILE, sMsg);
                aKeyStore = null;
              }
          }
          catch (final Exception ex)
          {
            final String sMsg = "The key store could not be loaded with the provided password. ";
            LOGGER.warn (sMsg + "Technical details: ", ex);
            aFormErrors.addFieldError (FIELD_KEYSTORE_PW,
                                       sMsg + BootstrapTechnicalUI.getTechnicalDetailsString (ex, aDisplayLocale));
            aKeyStore = null;
          }
        }

    SSLSocketFactory aSocketFactory = null;
    if (aKeyStore != null)
    {
      // Try to create the socket factory from the provided key store
      try
      {
        final KeyManagerFactory aKeyManagerFactory = KeyManagerFactory.getInstance ("SunX509");
        aKeyManagerFactory.init (aKeyStore, sKeyStorePassword.toCharArray ());

        final SSLContext aSSLContext = SSLContext.getInstance ("TLS");
        aSSLContext.init (aKeyManagerFactory.getKeyManagers (),
                          new TrustManager [] { new TrustManagerTrustAll (false) },
                          null);
        aSocketFactory = aSSLContext.getSocketFactory ();
        LOGGER.info ("Successfully created TLS socket factory with the provided keystore password!");
      }
      catch (final Exception ex)
      {
        final String sMsg = "Failed to use the provided key store for TLS connection. ";
        LOGGER.warn (sMsg + "Technical details: ", ex);
        aFormErrors.addFieldError (FIELD_KEYSTORE_FILE,
                                   sMsg + BootstrapTechnicalUI.getTechnicalDetailsString (ex, aDisplayLocale));
      }
    }
    return aSocketFactory;
  }

  @NonNull
  private static ManageServiceMetadataServiceCaller _create (@NonNull final ISMLInfo aSML,
                                                             @NonNull final SSLSocketFactory aSocketFactory)
  {
    final ManageServiceMetadataServiceCaller ret = new ManageServiceMetadataServiceCaller (aSML);
    ret.setSSLSocketFactory (aSocketFactory);
    return ret;
  }

  private void _registerSMPtoSML (@NonNull final WebPageExecutionContext aWPEC,
                                  @NonNull final FormErrorList aFormErrors)
  {
    final HCNodeList aNodeList = aWPEC.getNodeList ();
    final Locale aDisplayLocale = aWPEC.getDisplayLocale ();
    final ISMLConfigurationManager aSMLConfigurationMgr = PhotonPeppolMetaManager.getSMLConfigurationMgr ();
    final String sSMLID = aWPEC.params ().getAsString (FIELD_SML_ID);
    final ISMLConfiguration aSMLInfo = aSMLConfigurationMgr.getSMLConfigurationfID (sSMLID);
    final String sSMPID = aWPEC.params ().getAsString (FIELD_SMP_ID);
    final String sLogicalAddress = aWPEC.params ().getAsString (FIELD_LOGICAL_ADDRESS);
    final String sKeyStoreType = aWPEC.params ().getAsString (FIELD_KEYSTORE_TYPE);
    final EKeyStoreType eKeyStoreType = EKeyStoreType.getFromIDOrNull (sKeyStoreType);
    final IFileItem aKeyStoreFile = aWPEC.params ().getAsFileItem (FIELD_KEYSTORE_FILE);
    final String sKeyStorePassword = aWPEC.params ().getAsString (FIELD_KEYSTORE_PW);

    if (aSMLInfo == null)
      aFormErrors.addFieldError (FIELD_SML_ID, "A valid SML must be selected!");

    if (StringHelper.isEmpty (sSMPID))
      aFormErrors.addFieldError (FIELD_SMP_ID, "A non-empty SMP ID must be provided!");
    else
      if (!RegExHelper.stringMatchesPattern (PeppolUITypes.PATTERN_SMP_ID, sSMPID))
        aFormErrors.addFieldError (FIELD_SMP_ID,
                                   "The provided SMP ID contains invalid characters. It must match the following regular expression: " +
                                                 PeppolUITypes.PATTERN_SMP_ID);

    if (StringHelper.isEmpty (sLogicalAddress))
      aFormErrors.addFieldError (FIELD_LOGICAL_ADDRESS,
                                 "A logical address must be provided in the form 'http://smp.example.org'!");
    else
    {
      final URL aURL = URLHelper.getAsURL (sLogicalAddress);
      if (aURL == null)
        aFormErrors.addFieldError (FIELD_LOGICAL_ADDRESS,
                                   "The provided logical address seems not be a URL! Please use the form 'http://smp.example.org'");
    }

    final SSLSocketFactory aSocketFactory = _loadKeyStoreAndCreateSSLSocketFactory (eKeyStoreType,
                                                                                    SECURITY_PROVIDER,
                                                                                    aKeyStoreFile,
                                                                                    sKeyStorePassword,
                                                                                    aFormErrors,
                                                                                    aDisplayLocale);

    if (aFormErrors.isEmpty ())
    {
      try
      {
        final ManageServiceMetadataServiceCaller aCaller = _create (aSMLInfo.getSMLInfo (), aSocketFactory);
        aCaller.create (sSMPID, "1.1.1.1", sLogicalAddress);

        final String sMsg = "Successfully registered SMP '" +
                            sSMPID +
                            "' with logical address '" +
                            sLogicalAddress +
                            "' to the SML '" +
                            aSMLInfo.getSMLInfo ().getManagementServiceURL () +
                            "'.";
        LOGGER.info (LogEscapeHelper.getEscaped (sMsg));
        aNodeList.addChild (success (sMsg));
        AuditHelper.onAuditExecuteSuccess ("smp-sml-create",
                                           sSMPID,
                                           sLogicalAddress,
                                           aSMLInfo.getSMLInfo ().getManagementServiceURL ());
      }
      catch (final Exception ex)
      {
        final String sMsg = "Error registering SMP '" +
                            sSMPID +
                            "' with logical address '" +
                            sLogicalAddress +
                            "' to the SML '" +
                            aSMLInfo.getSMLInfo ().getManagementServiceURL () +
                            "'.";
        LOGGER.warn (LogEscapeHelper.getEscaped (sMsg) + " Technical details:", ex);
        aNodeList.addChild (error (sMsg).addChild (BootstrapTechnicalUI.getTechnicalDetailsNode (ex, aDisplayLocale)));
        AuditHelper.onAuditExecuteFailure ("smp-sml-create",
                                           sSMPID,
                                           sLogicalAddress,
                                           aSMLInfo.getSMLInfo ().getManagementServiceURL (),
                                           ex.getClass (),
                                           ex.getMessage ());
      }
    }
    else
      aNodeList.addChild (BootstrapWebPageUIHandler.INSTANCE.createIncorrectInputBox (aWPEC));
  }

  private void _updateSMPatSML (@NonNull final WebPageExecutionContext aWPEC, @NonNull final FormErrorList aFormErrors)
  {
    final HCNodeList aNodeList = aWPEC.getNodeList ();
    final Locale aDisplayLocale = aWPEC.getDisplayLocale ();
    final ISMLConfigurationManager aSMLConfigurationMgr = PhotonPeppolMetaManager.getSMLConfigurationMgr ();
    final String sSMLID = aWPEC.params ().getAsString (FIELD_SML_ID);
    final ISMLConfiguration aSMLInfo = aSMLConfigurationMgr.getSMLConfigurationfID (sSMLID);
    final String sSMPID = aWPEC.params ().getAsString (FIELD_SMP_ID);
    final String sLogicalAddress = aWPEC.params ().getAsString (FIELD_LOGICAL_ADDRESS);
    final String sKeyStoreType = aWPEC.params ().getAsString (FIELD_KEYSTORE_TYPE);
    final EKeyStoreType eKeyStoreType = EKeyStoreType.getFromIDOrNull (sKeyStoreType);
    final IFileItem aKeyStoreFile = aWPEC.params ().getAsFileItem (FIELD_KEYSTORE_FILE);
    final String sKeyStorePassword = aWPEC.params ().getAsString (FIELD_KEYSTORE_PW);

    if (aSMLInfo == null)
      aFormErrors.addFieldError (FIELD_SML_ID, "A valid SML must be selected!");

    if (StringHelper.isEmpty (sSMPID))
      aFormErrors.addFieldError (FIELD_SMP_ID, "A non-empty SMP ID must be provided!");
    else
      if (!RegExHelper.stringMatchesPattern (PeppolUITypes.PATTERN_SMP_ID, sSMPID))
        aFormErrors.addFieldError (FIELD_SMP_ID,
                                   "The provided SMP ID contains invalid characters. It must match the following regular expression: " +
                                                 PeppolUITypes.PATTERN_SMP_ID);

    if (StringHelper.isEmpty (sLogicalAddress))
      aFormErrors.addFieldError (FIELD_LOGICAL_ADDRESS,
                                 "A logical address must be provided in the form 'http://smp.example.org'!");
    else
    {
      final URL aURL = URLHelper.getAsURL (sLogicalAddress);
      if (aURL == null)
        aFormErrors.addFieldError (FIELD_LOGICAL_ADDRESS,
                                   "The provided logical address seems not be a URL! Please use the form 'http://smp.example.org'");
    }

    final SSLSocketFactory aSocketFactory = _loadKeyStoreAndCreateSSLSocketFactory (eKeyStoreType,
                                                                                    SECURITY_PROVIDER,
                                                                                    aKeyStoreFile,
                                                                                    sKeyStorePassword,
                                                                                    aFormErrors,
                                                                                    aDisplayLocale);

    if (aFormErrors.isEmpty ())
    {
      try
      {
        final ManageServiceMetadataServiceCaller aCaller = _create (aSMLInfo.getSMLInfo (), aSocketFactory);
        aCaller.update (sSMPID, "1.1.1.1", sLogicalAddress);

        final String sMsg = "Successfully updated SMP '" +
                            sSMPID +
                            "' with logical address '" +
                            sLogicalAddress +
                            "' at the SML '" +
                            aSMLInfo.getSMLInfo ().getManagementServiceURL () +
                            "'.";
        LOGGER.info (LogEscapeHelper.getEscaped (sMsg));
        aNodeList.addChild (success (sMsg));
        AuditHelper.onAuditExecuteSuccess ("smp-sml-update",
                                           sSMPID,
                                           sLogicalAddress,
                                           aSMLInfo.getSMLInfo ().getManagementServiceURL ());
      }
      catch (final Exception ex)
      {
        final String sMsg = "Error updating SMP '" +
                            sSMPID +
                            "' with logical address '" +
                            sLogicalAddress +
                            "' to the SML '" +
                            aSMLInfo.getSMLInfo ().getManagementServiceURL () +
                            "'.";
        LOGGER.warn (LogEscapeHelper.getEscaped (sMsg) + " Technical details:", ex);
        aNodeList.addChild (error (sMsg).addChild (BootstrapTechnicalUI.getTechnicalDetailsNode (ex, aDisplayLocale)));
        AuditHelper.onAuditExecuteFailure ("smp-sml-update",
                                           sSMPID,
                                           sLogicalAddress,
                                           aSMLInfo.getSMLInfo ().getManagementServiceURL (),
                                           ex.getClass (),
                                           ex.getMessage ());
      }
    }
    else
      aNodeList.addChild (BootstrapWebPageUIHandler.INSTANCE.createIncorrectInputBox (aWPEC));
  }

  private void _deleteSMPfromSML (@NonNull final WebPageExecutionContext aWPEC,
                                  @NonNull final FormErrorList aFormErrors)
  {
    final HCNodeList aNodeList = aWPEC.getNodeList ();
    final Locale aDisplayLocale = aWPEC.getDisplayLocale ();
    final ISMLConfigurationManager aSMLConfigurationMgr = PhotonPeppolMetaManager.getSMLConfigurationMgr ();
    final String sSMLID = aWPEC.params ().getAsString (FIELD_SML_ID);
    final ISMLConfiguration aSMLInfo = aSMLConfigurationMgr.getSMLConfigurationfID (sSMLID);
    final String sSMPID = aWPEC.params ().getAsString (FIELD_SMP_ID);
    final String sKeyStoreType = aWPEC.params ().getAsString (FIELD_KEYSTORE_TYPE);
    final EKeyStoreType eKeyStoreType = EKeyStoreType.getFromIDOrNull (sKeyStoreType);
    final IFileItem aKeyStoreFile = aWPEC.params ().getAsFileItem (FIELD_KEYSTORE_FILE);
    final String sKeyStorePassword = aWPEC.params ().getAsString (FIELD_KEYSTORE_PW);

    if (aSMLInfo == null)
      aFormErrors.addFieldError (FIELD_SML_ID, "A valid SML must be selected!");

    if (StringHelper.isEmpty (sSMPID))
      aFormErrors.addFieldError (FIELD_SMP_ID, "A non-empty SMP ID must be provided!");
    else
      if (!RegExHelper.stringMatchesPattern (PeppolUITypes.PATTERN_SMP_ID, sSMPID))
        aFormErrors.addFieldError (FIELD_SMP_ID,
                                   "The provided SMP ID contains invalid characters. It must match the following regular expression: " +
                                                 PeppolUITypes.PATTERN_SMP_ID);

    final SSLSocketFactory aSocketFactory = _loadKeyStoreAndCreateSSLSocketFactory (eKeyStoreType,
                                                                                    SECURITY_PROVIDER,
                                                                                    aKeyStoreFile,
                                                                                    sKeyStorePassword,
                                                                                    aFormErrors,
                                                                                    aDisplayLocale);

    if (aFormErrors.isEmpty ())
    {
      try
      {
        final ManageServiceMetadataServiceCaller aCaller = _create (aSMLInfo.getSMLInfo (), aSocketFactory);
        aCaller.delete (sSMPID);

        final String sMsg = "Successfully deleted SMP '" +
                            sSMPID +
                            "' from the SML '" +
                            aSMLInfo.getSMLInfo ().getManagementServiceURL () +
                            "'.";
        LOGGER.info (LogEscapeHelper.getEscaped (sMsg));
        aNodeList.addChild (success (sMsg));
        AuditHelper.onAuditExecuteSuccess ("smp-sml-delete", sSMPID, aSMLInfo.getSMLInfo ().getManagementServiceURL ());
      }
      catch (final Exception ex)
      {
        final String sMsg = "Error deleting SMP '" +
                            sSMPID +
                            "' from the SML '" +
                            aSMLInfo.getSMLInfo ().getManagementServiceURL () +
                            "'.";
        LOGGER.warn (LogEscapeHelper.getEscaped (sMsg) + " Technical details:", ex);
        aNodeList.addChild (error (sMsg).addChild (BootstrapTechnicalUI.getTechnicalDetailsNode (ex, aDisplayLocale)));
        AuditHelper.onAuditExecuteFailure ("smp-sml-delete",
                                           sSMPID,
                                           aSMLInfo.getSMLInfo ().getManagementServiceURL (),
                                           ex.getClass (),
                                           ex.getMessage ());
      }
    }
    else
      aNodeList.addChild (BootstrapWebPageUIHandler.INSTANCE.createIncorrectInputBox (aWPEC));
  }

  private void _updateSMPCertAtSML (@NonNull final WebPageExecutionContext aWPEC,
                                    @NonNull final FormErrorList aFormErrors)
  {
    final HCNodeList aNodeList = aWPEC.getNodeList ();
    final Locale aDisplayLocale = aWPEC.getDisplayLocale ();
    final ISMLConfigurationManager aSMLConfigurationMgr = PhotonPeppolMetaManager.getSMLConfigurationMgr ();
    final LocalDate aNow = PDTFactory.getCurrentLocalDate ();
    final String sSMLID = aWPEC.params ().getAsString (FIELD_SML_ID);
    final ISMLConfiguration aSMLConfig = aSMLConfigurationMgr.getSMLConfigurationfID (sSMLID);
    final String sKeyStoreType = aWPEC.params ().getAsString (FIELD_KEYSTORE_TYPE);
    final EKeyStoreType eKeyStoreType = EKeyStoreType.getFromIDOrNull (sKeyStoreType);
    final IFileItem aKeyStoreFile = aWPEC.params ().getAsFileItem (FIELD_KEYSTORE_FILE);
    final String sKeyStorePassword = aWPEC.params ().getAsString (FIELD_KEYSTORE_PW);
    final String sMigrationDate = aWPEC.params ().getAsString (FIELD_PM_MIGRATION_DATE);
    final LocalDate aMigrationDate = PDTFromString.getLocalDateFromString (sMigrationDate, aDisplayLocale);
    final String sMigrationPublicCert = aWPEC.params ().getAsStringTrimmed (FIELD_PM_PUBLIC_CERT);
    X509Certificate aMigrationPublicCert = null;

    if (aSMLConfig == null)
      aFormErrors.addFieldError (FIELD_SML_ID, "A valid SML must be selected!");

    if (StringHelper.isNotEmpty (sMigrationDate))
    {
      if (aMigrationDate == null)
        aFormErrors.addFieldError (FIELD_PM_MIGRATION_DATE,
                                   "The provided certificate migration date '" + sMigrationDate + "' is invalid!");
      else
        if (aMigrationDate.compareTo (aNow) <= 0)
          aFormErrors.addFieldError (FIELD_PM_MIGRATION_DATE, "The certificate migration date must be in the future!");
    }

    if (StringHelper.isEmpty (sMigrationPublicCert))
    {
      aFormErrors.addFieldError (FIELD_PM_PUBLIC_CERT, "A new public certificate must be provided.");
    }
    else
    {
      aMigrationPublicCert = new CertificateDecodeHelper ().source (sMigrationPublicCert)
                                                           .pemEncoded (true)
                                                           .getDecodedOrNull ();
      if (aMigrationPublicCert == null)
      {
        aFormErrors.addFieldError (FIELD_PM_PUBLIC_CERT,
                                   "The provided public certificate cannot be parsed as a X.509 certificate.");
      }
      else
      {
        try
        {
          aMigrationPublicCert.checkValidity ();
        }
        catch (final CertificateExpiredException ex)
        {
          aFormErrors.addFieldError (FIELD_PM_PUBLIC_CERT, "The provided public certificate is already expired!");
          aMigrationPublicCert = null;
        }
        catch (final CertificateNotYetValidException ex)
        {
          // That's okay
        }

        if (!sMigrationPublicCert.startsWith (CertificateHelper.BEGIN_CERTIFICATE))
          aFormErrors.addFieldError (FIELD_PM_PUBLIC_CERT,
                                     "The provided value must start with '" +
                                                           CertificateHelper.BEGIN_CERTIFICATE +
                                                           "' (without the quotes)");
        if (!sMigrationPublicCert.endsWith (CertificateHelper.END_CERTIFICATE))
          aFormErrors.addFieldError (FIELD_PM_PUBLIC_CERT,
                                     "The provided value must end with '" +
                                                           CertificateHelper.END_CERTIFICATE +
                                                           "' (without the quotes)");
      }
    }

    if (aMigrationPublicCert != null)
    {
      final LocalDate aNotBefore = PDTFactory.createLocalDate (aMigrationPublicCert.getNotBefore ());
      final LocalDate aNotAfter = PDTFactory.createLocalDate (aMigrationPublicCert.getNotAfter ());

      if (aMigrationDate != null)
      {
        if (aMigrationDate.isBefore (aNotBefore))
          aFormErrors.addFieldError (FIELD_PM_MIGRATION_DATE,
                                     "The provided certificate migration date " +
                                                              PDTToString.getAsString (aMigrationDate, aDisplayLocale) +
                                                              " must not be before the certificate NotBefore date " +
                                                              PDTToString.getAsString (aNotBefore, aDisplayLocale) +
                                                              "!");

        if (aMigrationDate.isAfter (aNotAfter))
          aFormErrors.addFieldError (FIELD_PM_MIGRATION_DATE,
                                     "The provided certificate migration date " +
                                                              PDTToString.getAsString (aMigrationDate, aDisplayLocale) +
                                                              " must not be after the certificate NotAfter date " +
                                                              PDTToString.getAsString (aNotAfter, aDisplayLocale) +
                                                              "!");
      }
      else
      {
        if (aNotBefore.compareTo (aNow) <= 0)
          aFormErrors.addFieldError (FIELD_PM_PUBLIC_CERT,
                                     "The effective certificate migration date (" +
                                                           PDTToString.getAsString (aNotBefore, aDisplayLocale) +
                                                           " - taken from the new public certificate) must be in the future!");
      }
    }

    final SSLSocketFactory aSocketFactory = _loadKeyStoreAndCreateSSLSocketFactory (eKeyStoreType,
                                                                                    SECURITY_PROVIDER,
                                                                                    aKeyStoreFile,
                                                                                    sKeyStorePassword,
                                                                                    aFormErrors,
                                                                                    aDisplayLocale);

    if (aFormErrors.isEmpty ())
    {
      final BDMSLClient aCaller = new BDMSLClient (aSMLConfig.getSMLInfo ());
      aCaller.setSSLSocketFactory (aSocketFactory);

      try
      {
        aCaller.prepareChangeCertificate (sMigrationPublicCert, aMigrationDate);

        final OffsetDateTime aNowDateTime = PDTFactory.getCurrentOffsetDateTime ();
        final OffsetDateTime aNotBefore = PDTFactory.createOffsetDateTime (aMigrationPublicCert.getNotBefore ());
        final OffsetDateTime aNotAfter = PDTFactory.createOffsetDateTime (aMigrationPublicCert.getNotAfter ());

        final LocalDate aEffectiveMigrationDate = aMigrationDate != null ? aMigrationDate : aNotBefore.toLocalDate ();
        final String sMsg = "Successfully prepared migration of SMP certificate at SML '" +
                            aSMLConfig.getSMLInfo ().getManagementServiceURL () +
                            "' to be exchanged at " +
                            PDTToString.getAsString (aEffectiveMigrationDate, aDisplayLocale) +
                            ".";
        LOGGER.info (sMsg);

        aNodeList.addChild (success ().addChildren (div (sMsg),
                                                    div ("Issuer: " +
                                                         CertificateUI.getCertIssuer (aMigrationPublicCert)),
                                                    div ("Subject: " +
                                                         CertificateUI.getCertSubject (aMigrationPublicCert)),
                                                    div ("Not before: ").addChild (CertificateUI.getNodeCertNotBefore (aNotBefore,
                                                                                                                       aNowDateTime,
                                                                                                                       aDisplayLocale)),
                                                    div ("Not after: ").addChild (CertificateUI.getNodeCertNotAfter (aNotAfter,
                                                                                                                     aNowDateTime,
                                                                                                                     aDisplayLocale))));

        AuditHelper.onAuditExecuteSuccess ("smp-sml-update-cert",
                                           aSMLConfig.getSMLInfo ().getManagementServiceURL (),
                                           sMigrationPublicCert,
                                           aMigrationDate);
      }
      catch (final com.helger.peppol.smlclient.bdmsl.BadRequestFault |
             com.helger.peppol.smlclient.bdmsl.InternalErrorFault | com.helger.peppol.smlclient.bdmsl.NotFoundFault |
             com.helger.peppol.smlclient.bdmsl.UnauthorizedFault | ClientTransportException ex)
      {
        final String sMsg = "Error preparing migration of SMP certificate at SML '" +
                            aSMLConfig.getSMLInfo ().getManagementServiceURL () +
                            "'.";
        LOGGER.warn (sMsg + " Technical details", ex);
        aNodeList.addChild (error (sMsg).addChild (BootstrapTechnicalUI.getTechnicalDetailsNode (ex, aDisplayLocale)));
        AuditHelper.onAuditExecuteFailure ("smp-sml-update-cert",
                                           aSMLConfig.getSMLInfo ().getManagementServiceURL (),
                                           sMigrationPublicCert,
                                           aMigrationDate,
                                           ex.getClass (),
                                           ex.getMessage ());
      }
    }
    else
      aNodeList.addChild (BootstrapWebPageUIHandler.INSTANCE.createIncorrectInputBox (aWPEC));
  }

  private static final class HCKeyStoreTypeSelect extends HCExtSelect
  {
    public HCKeyStoreTypeSelect (final IHCRequestField aRF)
    {
      super (aRF);
      for (final var e : EKeyStoreType.values ())
        addOption (e.getID (), e.getID (), e == EKeyStoreType.PKCS12);
    }
  }

  @Override
  protected void fillContent (@NonNull final WebPageExecutionContext aWPEC)
  {
    final HCNodeList aNodeList = aWPEC.getNodeList ();
    final Locale aDisplayLocale = aWPEC.getDisplayLocale ();
    final FormErrorList aFormErrors = new FormErrorList ();
    final boolean bShowInput = true;

    aNodeList.addChild (warn ("Note: as of ").addChild (new HCA (new SimpleURL ("https://github.com/phax/phoss-smp")).addChild ("phoss SMP server 5.0.0 beta 1"))
                                             .addChild (" this registration feature is contained directly in the SMP software! So you don't need to send your certificates over the Internet anymore!"));

    if (aWPEC.hasAction (CPageParam.ACTION_PERFORM))
    {
      if (aWPEC.hasSubAction (SUBACTION_SMP_REGISTER))
        _registerSMPtoSML (aWPEC, aFormErrors);
      else
        if (aWPEC.hasSubAction (SUBACTION_SMP_UPDATE))
          _updateSMPatSML (aWPEC, aFormErrors);
        else
          if (aWPEC.hasSubAction (SUBACTION_SMP_DELETE))
            _deleteSMPfromSML (aWPEC, aFormErrors);
          else
            if (aWPEC.hasSubAction (SUBACTION_SMP_UPDATE_CERT))
              _updateSMPCertAtSML (aWPEC, aFormErrors);
    }

    if (bShowInput)
    {
      final int nLeft = 2;
      final BootstrapTabBox aTabBox = new BootstrapTabBox ();

      // Register SMP at SML
      {
        final BootstrapForm aForm = getUIHandler ().createFormSelf (aWPEC);
        aForm.setEncTypeFileUpload ().setLeft (nLeft);
        aForm.addChild (info ("Register a new SMP to the SML. This must only be done once per SMP!"));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("SML")
                                                     .setCtrl (new SMLConfigurationSelect (new RequestField (FIELD_SML_ID),
                                                                                           false))
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_SML_ID)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("SMP ID")
                                                     .setCtrl (new HCEdit (new RequestField (FIELD_SMP_ID)).setPlaceholder ("Your SMP ID"))
                                                     .setHelpText (HELPTEXT_SMP_ID)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_SMP_ID)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("Logical address")
                                                     .setCtrl (new HCEdit (new RequestField (FIELD_LOGICAL_ADDRESS)).setPlaceholder ("The domain name of your SMP server. E.g. http://smp.example.org"))
                                                     .setHelpText (HELPTEXT_LOGICAL_ADDRESS)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_LOGICAL_ADDRESS)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("SMP key store type")
                                                     .setCtrl (new HCKeyStoreTypeSelect (new RequestField (FIELD_KEYSTORE_TYPE)))
                                                     .setHelpText (HELPTEXT_KEYSTORE_TYPE)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_KEYSTORE_TYPE)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("SMP key store")
                                                     .setCtrl (new BootstrapFileUpload (FIELD_KEYSTORE_FILE,
                                                                                        aDisplayLocale))
                                                     .setHelpText (HELPTEXT_KEYSTORE_FILE)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_KEYSTORE_FILE)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabel ("SMP key store password")
                                                     .setCtrl (new HCEditPassword (FIELD_KEYSTORE_PW).setPlaceholder ("The password for the SMP keystore. May be empty."))
                                                     .setHelpText (HELPTEXT_KEYSTORE_PW)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_KEYSTORE_PW)));

        final BootstrapButtonToolbar aToolbar = aForm.addAndReturnChild (new BootstrapButtonToolbar (aWPEC));
        aToolbar.addHiddenField (CPageParam.PARAM_ACTION, CPageParam.ACTION_PERFORM);
        aToolbar.addHiddenField (CPageParam.PARAM_SUBACTION, SUBACTION_SMP_REGISTER);
        aToolbar.addSubmitButton ("Register SMP at SML");

        aTabBox.addTab ("register", "Register SMP to SML", aForm, aWPEC.hasSubAction (SUBACTION_SMP_REGISTER));
      }

      // Update SMP at SML
      {
        final BootstrapForm aForm = getUIHandler ().createFormSelf (aWPEC);
        aForm.setEncTypeFileUpload ().setLeft (nLeft);
        aForm.addChild (info ("Update an existing SMP at the SML. This must only be done when either the IP address or the host name of the SMP changed!"));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("SML")
                                                     .setCtrl (new SMLConfigurationSelect (new RequestField (FIELD_SML_ID),
                                                                                           false))
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_SML_ID)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("SMP ID")
                                                     .setCtrl (new HCEdit (new RequestField (FIELD_SMP_ID)).setPlaceholder ("Your SMP ID"))
                                                     .setHelpText (HELPTEXT_SMP_ID)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_SMP_ID)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("Logical address")
                                                     .setCtrl (new HCEdit (new RequestField (FIELD_LOGICAL_ADDRESS)).setPlaceholder ("The domain name of your SMP server. E.g. http://smp.example.org"))
                                                     .setHelpText (HELPTEXT_LOGICAL_ADDRESS)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_LOGICAL_ADDRESS)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("SMP key store type")
                                                     .setCtrl (new HCKeyStoreTypeSelect (new RequestField (FIELD_KEYSTORE_TYPE)))
                                                     .setHelpText (HELPTEXT_KEYSTORE_TYPE)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_KEYSTORE_TYPE)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("SMP key store")
                                                     .setCtrl (new BootstrapFileUpload (FIELD_KEYSTORE_FILE,
                                                                                        aDisplayLocale))
                                                     .setHelpText (HELPTEXT_KEYSTORE_FILE)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_KEYSTORE_FILE)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabel ("SMP key store password")
                                                     .setCtrl (new HCEditPassword (FIELD_KEYSTORE_PW).setPlaceholder ("The password for the SMP keystore. May be empty."))
                                                     .setHelpText (HELPTEXT_KEYSTORE_PW)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_KEYSTORE_PW)));

        final BootstrapButtonToolbar aToolbar = aForm.addAndReturnChild (new BootstrapButtonToolbar (aWPEC));
        aToolbar.addHiddenField (CPageParam.PARAM_ACTION, CPageParam.ACTION_PERFORM);
        aToolbar.addHiddenField (CPageParam.PARAM_SUBACTION, SUBACTION_SMP_UPDATE);
        aToolbar.addSubmitButton ("Update SMP at SML");

        aTabBox.addTab ("update", "Update SMP at SML", aForm, aWPEC.hasSubAction (SUBACTION_SMP_UPDATE));
      }

      // Delete SMP from SML
      {
        final BootstrapForm aForm = getUIHandler ().createFormFileUploadSelf (aWPEC);
        aForm.setLeft (nLeft);
        aForm.addChild (info ("Delete an existing SMP from the SML."));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("SML")
                                                     .setCtrl (new SMLConfigurationSelect (new RequestField (FIELD_SML_ID),
                                                                                           false))
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_SML_ID)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("SMP ID")
                                                     .setCtrl (new HCEdit (new RequestField (FIELD_SMP_ID)).setPlaceholder ("Your SMP ID"))
                                                     .setHelpText (HELPTEXT_SMP_ID)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_SMP_ID)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("SMP key store type")
                                                     .setCtrl (new HCKeyStoreTypeSelect (new RequestField (FIELD_KEYSTORE_TYPE)))
                                                     .setHelpText (HELPTEXT_KEYSTORE_TYPE)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_KEYSTORE_TYPE)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("SMP key store")
                                                     .setCtrl (new BootstrapFileUpload (FIELD_KEYSTORE_FILE,
                                                                                        aDisplayLocale))
                                                     .setHelpText (HELPTEXT_KEYSTORE_FILE)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_KEYSTORE_FILE)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabel ("SMP key store password")
                                                     .setCtrl (new HCEditPassword (FIELD_KEYSTORE_PW).setPlaceholder ("The password for the SMP keystore. May be empty."))
                                                     .setHelpText (HELPTEXT_KEYSTORE_PW)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_KEYSTORE_PW)));

        final BootstrapButtonToolbar aToolbar = aForm.addAndReturnChild (new BootstrapButtonToolbar (aWPEC));
        aToolbar.addHiddenField (CPageParam.PARAM_ACTION, CPageParam.ACTION_PERFORM);
        aToolbar.addHiddenField (CPageParam.PARAM_SUBACTION, SUBACTION_SMP_DELETE);
        aToolbar.addSubmitButton ("Delete SMP from SML");

        aTabBox.addTab ("delete", "Delete SMP from SML", aForm, aWPEC.hasSubAction (SUBACTION_SMP_DELETE));
      }

      // Update SMP certificate in SML
      {
        final BootstrapForm aForm = getUIHandler ().createFormFileUploadSelf (aWPEC);
        aForm.setLeft (nLeft);
        aForm.addChild (info ().addChildren (div ("Prepare the update of your Peppol SMP certificate in the future."),
                                             div ("This works only if your SMP certificate is NOT expired yet." +
                                                  " If your SMP certificate is already expired contact the ").addChild (a (new SimpleURL ("https://openpeppol.atlassian.net/servicedesk/customer/portal/1")).addChild ("Peppol Service Desk"))
                                                                                                             .addChild (" with your SMP ID, the new certificate and the requested exchange date!"),
                                             div ("Note: this is a custom extension that only works with the SML instances!")));
        aForm.addChild (warn ("It is your responsibility to update the Peppol certificate in your SMP at the specified time!"));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("SML")
                                                     .setCtrl (new SMLConfigurationSelect (new RequestField (FIELD_SML_ID),
                                                                                           false))
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_SML_ID)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("SMP key store type")
                                                     .setCtrl (new HCKeyStoreTypeSelect (new RequestField (FIELD_KEYSTORE_TYPE)))
                                                     .setHelpText (HELPTEXT_KEYSTORE_TYPE)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_KEYSTORE_TYPE)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("Existing/old SMP key store")
                                                     .setCtrl (new BootstrapFileUpload (FIELD_KEYSTORE_FILE,
                                                                                        aDisplayLocale))
                                                     .setHelpText (HELPTEXT_KEYSTORE_FILE)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_KEYSTORE_FILE)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabel ("Existing/old SMP key store password")
                                                     .setCtrl (new HCEditPassword (FIELD_KEYSTORE_PW).setPlaceholder ("The password for the existing SMP keystore. May be empty."))
                                                     .setHelpText (HELPTEXT_KEYSTORE_PW)
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_KEYSTORE_PW)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabel ("Certificate migration date")
                                                     .setCtrl (BootstrapDateTimePicker.create (FIELD_PM_MIGRATION_DATE,
                                                                                               aDisplayLocale,
                                                                                               EBootstrap5DateTimePickerMode.DATE)
                                                                                      .setMinDate (PDTFactory.getCurrentLocalDate ()
                                                                                                             .plusDays (1)))
                                                     .setHelpText ("The SML will replace the certificate at this date." +
                                                                   " It must be in the future and within the validity period of the provided new public certificate." +
                                                                   " If not provided, the 'valid from' part of the certificate is used.")
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_PM_MIGRATION_DATE)));
        aForm.addFormGroup (new BootstrapFormGroup ().setLabelMandatory ("New public certificate")
                                                     .setCtrl (new HCTextAreaAutosize (new RequestField (FIELD_PM_PUBLIC_CERT)).setRows (5))
                                                     .setHelpText (span ("Paste the public part of your new certificate here (using PEM encoding)." +
                                                                         " Do NOT paste your new private key here." +
                                                                         " Must start with ").addChild (code (CertificateHelper.BEGIN_CERTIFICATE))
                                                                                             .addChild (" and end with ")
                                                                                             .addChild (code (CertificateHelper.END_CERTIFICATE)))
                                                     .setErrorList (aFormErrors.getListOfField (FIELD_PM_PUBLIC_CERT)));

        final BootstrapButtonToolbar aToolbar = aForm.addAndReturnChild (new BootstrapButtonToolbar (aWPEC));
        aToolbar.addHiddenField (CPageParam.PARAM_ACTION, CPageParam.ACTION_PERFORM);
        aToolbar.addHiddenField (CPageParam.PARAM_SUBACTION, SUBACTION_SMP_UPDATE_CERT);
        aToolbar.addSubmitButton ("Prepare certificate update");

        aTabBox.addTab ("updatecert",
                        "Update SMP certificate at SML",
                        aForm,
                        aWPEC.hasSubAction (SUBACTION_SMP_UPDATE_CERT));
      }

      aNodeList.addChild (aTabBox);
    }
  }
}
