import api from './client.js'
import { idempotencyHeaders } from '@/utils/idempotency'

export const scanApi = {
  lookup:   (code, uldId) => api.get('/scan/lookup', { params: { code, uldId } }),
  piece:    (dto, idempotencyKey) =>
    api.post('/scan/piece', dto, { headers: idempotencyHeaders(idempotencyKey) }),
  undoLast: (uldId, mawbId) => api.delete('/scan/piece/last', { params: { uldId, mawbId } }),
}
