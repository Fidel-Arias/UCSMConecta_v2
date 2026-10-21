import { apiClient } from '../../../services/apiClient';
import { PageResponse } from '../../schools/types/schoolTypes';
import {
  Speaker,
  CreateSpeakerDTO,
  AcademicDegree,
  ConferenceDay,
  CreateConferenceDayDTO,
  TimeBlock,
  CreateTimeBlockDTO,
  Location,
  Presentation,
  CreatePresentationDTO,
  CreatePresentationSessionDTO,
  PresentationSpeaker,
  PresentationSession,
} from '../types/sessionTypes';

export const sessionsApi = {
  // --- GRADOS ACADÉMICOS ---
  async getAcademicDegrees(active = true): Promise<PageResponse<AcademicDegree>> {
    const response = await apiClient.get<PageResponse<AcademicDegree>>('/api/v2/academic-degrees', {
      params: { active, size: 100 },
    });
    return response.data;
  },

  // --- PONENTES / SPEAKERS ---
  async getSpeakers(search?: string, active?: boolean, page = 0, size = 50): Promise<PageResponse<Speaker>> {
    const params: Record<string, any> = { page, size };
    if (search) params.search = search;
    if (active !== undefined) params.active = active;

    const response = await apiClient.get<PageResponse<Speaker>>('/api/v2/speakers', { params });
    return response.data;
  },

  async createSpeaker(data: CreateSpeakerDTO): Promise<Speaker> {
    const response = await apiClient.post<Speaker>('/api/v2/speakers', data);
    return response.data;
  },

  async updateSpeaker(code: string, data: Partial<CreateSpeakerDTO & { isActive: boolean }>): Promise<Speaker> {
    const response = await apiClient.patch<Speaker>(`/api/v2/speakers/${code}`, data);
    return response.data;
  },

  // --- DÍAS DE CONFERENCIA ---
  async getConferenceDays(congressCode: string): Promise<PageResponse<ConferenceDay>> {
    const response = await apiClient.get<PageResponse<ConferenceDay>>(
      `/api/v2/congresses/${congressCode}/days`,
      { params: { size: 50 } }
    );
    return response.data;
  },

  async createConferenceDay(congressCode: string, data: CreateConferenceDayDTO): Promise<ConferenceDay> {
    const response = await apiClient.post<ConferenceDay>(
      `/api/v2/congresses/${congressCode}/days`,
      data
    );
    return response.data;
  },

  // --- BLOQUES HORARIOS ---
  async getTimeBlocks(congressCode: string, dayCode: string): Promise<PageResponse<TimeBlock>> {
    const response = await apiClient.get<PageResponse<TimeBlock>>(
      `/api/v2/congresses/${congressCode}/days/${dayCode}/time-blocks`,
      { params: { size: 50 } }
    );
    return response.data;
  },

  async createTimeBlock(congressCode: string, dayCode: string, data: CreateTimeBlockDTO): Promise<TimeBlock> {
    const response = await apiClient.post<TimeBlock>(
      `/api/v2/congresses/${congressCode}/days/${dayCode}/time-blocks`,
      data
    );
    return response.data;
  },

  async updateTimeBlock(
    congressCode: string,
    dayCode: string,
    timeBlockCode: string,
    data: Partial<CreateTimeBlockDTO & { isActive: boolean }>
  ): Promise<TimeBlock> {
    const response = await apiClient.patch<TimeBlock>(
      `/api/v2/congresses/${congressCode}/days/${dayCode}/time-blocks/${timeBlockCode}`,
      data
    );
    return response.data;
  },

  // --- UBICACIONES / AULAS ---
  async getLocations(activeOnly: boolean = true): Promise<PageResponse<Location>> {
    const response = await apiClient.get<PageResponse<Location>>('/api/v2/locations', {
      params: { size: 100, ...(activeOnly ? { active: true } : {}) },
    });
    return response.data;
  },

  // --- PONENCIAS ---
  async getPresentations(congressCode: string): Promise<PageResponse<Presentation>> {
    const response = await apiClient.get<PageResponse<Presentation>>(
      `/api/v2/congresses/${congressCode}/presentations`,
      { params: { size: 100 } }
    );
    return response.data;
  },

  async createPresentation(congressCode: string, data: CreatePresentationDTO): Promise<Presentation> {
    const response = await apiClient.post<Presentation>(
      `/api/v2/congresses/${congressCode}/presentations`,
      data
    );
    return response.data;
  },

  async updatePresentation(
    congressCode: string,
    presentationCode: string,
    data: Partial<CreatePresentationDTO & { isActive: boolean }>
  ): Promise<Presentation> {
    const response = await apiClient.patch<Presentation>(
      `/api/v2/congresses/${congressCode}/presentations/${presentationCode}`,
      data
    );
    return response.data;
  },

  async getPresentationSpeakers(congressCode: string, presentationCode: string): Promise<PresentationSpeaker[]> {
    const response = await apiClient.get<PresentationSpeaker[]>(
      `/api/v2/congresses/${congressCode}/presentations/${presentationCode}/speakers`
    );
    return response.data;
  },

  async assignSpeakerToPresentation(congressCode: string, presentationCode: string, speakerCode: string): Promise<void> {
    await apiClient.post(
      `/api/v2/congresses/${congressCode}/presentations/${presentationCode}/speakers`,
      { speakerCode }
    );
  },

  async removeSpeakerFromPresentation(congressCode: string, presentationCode: string, speakerCode: string): Promise<void> {
    await apiClient.delete(
      `/api/v2/congresses/${congressCode}/presentations/${presentationCode}/speakers/${speakerCode}`
    );
  },

  async createPresentationSession(congressCode: string, data: CreatePresentationSessionDTO): Promise<void> {
    await apiClient.post(
      `/api/v2/congresses/${congressCode}/sessions`,
      data
    );
  },

  async getPresentationSessions(congressCode: string): Promise<PageResponse<PresentationSession>> {
    const response = await apiClient.get<PageResponse<PresentationSession>>(
      `/api/v2/congresses/${congressCode}/sessions`,
      { params: { size: 100 } }
    );
    return response.data;
  },

  async updatePresentationSession(
    congressCode: string,
    sessionCode: string,
    data: { presentationCode?: string; timeBlockCode?: string; locationCode?: string; isActive?: boolean }
  ): Promise<PresentationSession> {
    const response = await apiClient.patch<PresentationSession>(
      `/api/v2/congresses/${congressCode}/sessions/${sessionCode}`,
      data
    );
    return response.data;
  },
};
