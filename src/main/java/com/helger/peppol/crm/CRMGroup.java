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
package com.helger.peppol.crm;

import org.jspecify.annotations.NonNull;

import com.helger.annotation.Nonempty;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.state.EChange;
import com.helger.base.tostring.ToStringGenerator;
import com.helger.base.type.ObjectType;
import com.helger.photon.security.object.StubObject;
import com.helger.tenancy.AbstractBusinessObject;

@NotThreadSafe
public class CRMGroup extends AbstractBusinessObject implements ICRMGroup
{
  public static final ObjectType OT_CRM_GROUP = new ObjectType ("crm-group");

  private String m_sDisplayName;
  private String m_sSenderEmailAddress;

  public CRMGroup (@NonNull @Nonempty final String sDisplayName, @NonNull @Nonempty final String sSenderEmailAddress)
  {
    this (StubObject.createForCurrentUser (), sDisplayName, sSenderEmailAddress);
  }

  CRMGroup (@NonNull @Nonempty final StubObject aStubObject,
            @NonNull @Nonempty final String sDisplayName,
            @NonNull @Nonempty final String sSenderEmailAddress)
  {
    super (aStubObject);
    setDisplayName (sDisplayName);
    setSenderEmailAddress (sSenderEmailAddress);
  }

  @NonNull
  public ObjectType getObjectType ()
  {
    return OT_CRM_GROUP;
  }

  @NonNull
  @Nonempty
  public String getDisplayName ()
  {
    return m_sDisplayName;
  }

  @NonNull
  public EChange setDisplayName (@NonNull @Nonempty final String sDisplayName)
  {
    ValueEnforcer.notEmpty (sDisplayName, "DisplayName");
    if (sDisplayName.equals (m_sDisplayName))
      return EChange.UNCHANGED;
    m_sDisplayName = sDisplayName;
    return EChange.CHANGED;
  }

  @NonNull
  @Nonempty
  public String getSenderEmailAddress ()
  {
    return m_sSenderEmailAddress;
  }

  @NonNull
  public EChange setSenderEmailAddress (@NonNull @Nonempty final String sSenderEmailAddress)
  {
    ValueEnforcer.notEmpty (sSenderEmailAddress, "SenderEmailAddress");
    if (sSenderEmailAddress.equals (m_sSenderEmailAddress))
      return EChange.UNCHANGED;
    m_sSenderEmailAddress = sSenderEmailAddress;
    return EChange.CHANGED;
  }

  @Override
  public String toString ()
  {
    return ToStringGenerator.getDerived (super.toString ())
                            .append ("DisplayName", m_sDisplayName)
                            .append ("SenderEmailAddress", m_sSenderEmailAddress)
                            .getToString ();
  }
}
