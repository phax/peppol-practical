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
package com.helger.peppol.comment.domain;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.annotation.Nonempty;
import com.helger.annotation.Nonnegative;
import com.helger.annotation.concurrent.NotThreadSafe;
import com.helger.annotation.style.ReturnsMutableCopy;
import com.helger.annotation.style.ReturnsMutableObject;
import com.helger.base.enforce.ValueEnforcer;
import com.helger.base.hashcode.HashCodeGenerator;
import com.helger.base.state.EChange;
import com.helger.base.type.ObjectType;
import com.helger.collection.commons.CommonsArrayList;
import com.helger.collection.commons.ICommonsCollection;
import com.helger.collection.commons.ICommonsList;
import com.helger.collection.hierarchy.visit.DefaultHierarchyVisitorCallback;
import com.helger.collection.hierarchy.visit.EHierarchyVisitorReturn;
import com.helger.tree.util.TreeVisitor;
import com.helger.tree.withid.DefaultTreeItemWithID;
import com.helger.tree.withid.unique.DefaultTreeWithGlobalUniqueID;

/**
 * This class represents a single thread of comments.
 *
 * @author Philip Helger
 */
@NotThreadSafe
public final class CommentThread implements ICommentThread
{
  public static final ObjectType TYPE_COMMENT_THREAD = new ObjectType ("comment-thread");

  private final String m_sID;
  private final DefaultTreeWithGlobalUniqueID <String, IComment> m_aTree;

  public CommentThread (@NonNull final IComment aInitialComment)
  {
    ValueEnforcer.notNull (aInitialComment, "InitialComment");

    m_aTree = new DefaultTreeWithGlobalUniqueID <> ();
    m_aTree.getRootItem ().createChildItem (aInitialComment.getID (), aInitialComment);
    m_sID = aInitialComment.getID ();
  }

  CommentThread (@NonNull final DefaultTreeWithGlobalUniqueID <String, IComment> aTree)
  {
    ValueEnforcer.notNull (aTree, "Tree");
    ValueEnforcer.notNull (aTree.getRootItem (), "Tree.RootItem");
    ValueEnforcer.isGT0 (aTree.getRootItem ().getChildCount (), "Tree.RootItem.Children");

    m_sID = aTree.getRootItem ().getChildAtIndex (0).getData ().getID ();
    m_aTree = aTree;
  }

  @NonNull
  public ObjectType getObjectType ()
  {
    return TYPE_COMMENT_THREAD;
  }

  @NonNull
  @Nonempty
  public String getID ()
  {
    return m_sID;
  }

  @NonNull
  @ReturnsMutableObject ("design")
  public DefaultTreeWithGlobalUniqueID <String, IComment> getTree ()
  {
    return m_aTree;
  }

  @NonNull
  public IComment getInitialComment ()
  {
    return m_aTree.getRootItem ().getChildAtIndex (0).getData ();
  }

  @NonNull
  public IComment addComment (@NonNull final IComment aParentComment, @NonNull final IComment aNewComment)
  {
    ValueEnforcer.notNull (aParentComment, "ParentComment");
    ValueEnforcer.notNull (aNewComment, "NewComment");

    // Resolve parent item
    final DefaultTreeItemWithID <String, IComment> aTreeItem = m_aTree.getItemWithID (aParentComment.getID ());
    if (aTreeItem == null)
      throw new IllegalArgumentException ("Failed to resolve parent comment '" + aParentComment.getID () + "'");

    aTreeItem.createChildItem (aNewComment.getID (), aNewComment);
    return aNewComment;
  }

  @NonNull
  public EChange updateCommentState (@Nullable final String sCommentID, @NonNull final ECommentState eNewState)
  {
    final IComment aComment = m_aTree.getItemDataWithID (sCommentID);
    if (aComment instanceof final IMutableComment aMutableComment)
      return aMutableComment.setState (eNewState);
    return EChange.UNCHANGED;
  }

  @Nonnegative
  public int getTotalCommentCount ()
  {
    return m_aTree.getItemCount ();
  }

  @NonNull
  @ReturnsMutableCopy
  public ICommonsCollection <IComment> getAllComments ()
  {
    return m_aTree.getAllItemDatas ();
  }

  @Nonnegative
  public int getTotalActiveCommentCount ()
  {
    int ret = 0;
    for (final IComment aComment : m_aTree.getAllItemDatas ())
      if (!aComment.isDeleted ())
        ++ret;
    return ret;
  }

  /**
   * @return A list of all active (not deleted) comments in this thread
   */
  @NonNull
  @ReturnsMutableCopy
  public ICommonsCollection <IComment> getAllActiveComments ()
  {
    final ICommonsList <IComment> ret = new CommonsArrayList <> ();
    for (final IComment aComment : m_aTree.getAllItemDatas ())
      if (!aComment.isDeleted ())
        ret.add (aComment);
    return ret;
  }

  @Nullable
  public IComment getCommentOfID (@Nullable final String sCommentID)
  {
    final DefaultTreeItemWithID <String, IComment> aTreeItem = m_aTree.getItemWithID (sCommentID);
    return aTreeItem == null ? null : aTreeItem.getData ();
  }

  public void iterateAllComments (@NonNull final ICommentIterationCallback aCallback)
  {
    TreeVisitor.visitTreeItem (m_aTree.getRootItem (),
                               new DefaultHierarchyVisitorCallback <DefaultTreeItemWithID <String, IComment>> ()
                               {
                                 @Override
                                 public EHierarchyVisitorReturn onItemBeforeChildren (@NonNull final DefaultTreeItemWithID <String, IComment> aItem)
                                 {
                                   aCallback.onCommentStart (getLevel (),
                                                             aItem.getParent ().getData (),
                                                             aItem.getData ());
                                   return EHierarchyVisitorReturn.CONTINUE;
                                 }

                                 @Override
                                 public EHierarchyVisitorReturn onItemAfterChildren (@NonNull final DefaultTreeItemWithID <String, IComment> aItem)
                                 {
                                   aCallback.onCommentEnd (getLevel (),
                                                           aItem.getParent ().getData (),
                                                           aItem.getData ());
                                   return EHierarchyVisitorReturn.CONTINUE;
                                 }
                               });
  }

  @Override
  public boolean equals (final Object o)
  {
    if (o == this)
      return true;
    if (o == null || !getClass ().equals (o.getClass ()))
      return false;
    final CommentThread rhs = (CommentThread) o;
    return m_sID.equals (rhs.m_sID) && m_aTree.equals (rhs.m_aTree);
  }

  @Override
  public int hashCode ()
  {
    return new HashCodeGenerator (this).append (m_sID).append (m_aTree).getHashCode ();
  }
}
