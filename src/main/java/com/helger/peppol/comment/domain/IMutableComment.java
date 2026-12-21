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

import com.helger.base.state.EChange;

/**
 * Mutable extension of {@link IComment}.
 *
 * @author Philip Helger
 */
public interface IMutableComment extends IComment
{
  /**
   * Change the state of the comment.
   *
   * @param eState
   *        The new state. May not be <code>null</code>.
   * @return {@link EChange}
   */
  @NonNull
  EChange setState (@NonNull ECommentState eState);

  /**
   * Increment the edit count and set the last modification date time to now.
   */
  // TODO not called yet - there is no flow to edit a comment
  void onCommentEdited ();

  /**
   * Increment the spam report count.
   */
  // TODO not called yet - there is no flow to report a comment as spam
  void onCommentSpamReport ();
}
