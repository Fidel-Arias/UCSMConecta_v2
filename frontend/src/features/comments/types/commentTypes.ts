export interface CongressCommentAuthor {
  participantCongressCode: string;
  participantCode: string;
  personCode: string;
  fullName: string;
}

export interface CongressComment {
  code: string;
  content: string | null;
  isActive: boolean;
  createdAt: string;
  editedAt?: string | null;
  deletedAt?: string | null;
  author: CongressCommentAuthor;
  parentCommentCode?: string | null;
  replies: CongressComment[];
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface CommentSearchParams {
  active?: boolean;
  rootOnly?: boolean;
  page?: number;
  size?: number;
}
