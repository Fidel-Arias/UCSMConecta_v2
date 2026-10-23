import { apiClient } from '../../../services/apiClient';
import type {
  CongressComment,
  CommentSearchParams,
  PageResponse,
} from '../types/commentTypes';

export const commentsApi = {
  /**
   * Obtiene los comentarios paginados de un congreso
   */
  async getComments(
    congressCode: string,
    params?: CommentSearchParams
  ): Promise<PageResponse<CongressComment>> {
    const response = await apiClient.get<PageResponse<CongressComment>>(
      `/api/v2/congresses/${congressCode}/comments`,
      {
        params: {
          active: params?.active,
          rootOnly: params?.rootOnly ?? false,
          page: params?.page ?? 0,
          size: params?.size ?? 20,
        },
      }
    );
    return response.data;
  },

  /**
   * Obtiene el detalle de un comentario por su código
   */
  async getCommentByCode(
    congressCode: string,
    commentCode: string
  ): Promise<CongressComment> {
    const response = await apiClient.get<CongressComment>(
      `/api/v2/congresses/${congressCode}/comments/${commentCode}`
    );
    return response.data;
  },

  /**
   * Elimina / Modera un comentario (baja lógica: isActive = false)
   */
  async deleteComment(
    congressCode: string,
    commentCode: string
  ): Promise<void> {
    await apiClient.delete(
      `/api/v2/congresses/${congressCode}/comments/${commentCode}`
    );
  },
};
