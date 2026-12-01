import api from './client'

function fileNameFrom(disposition, fallback) {
  const match = /filename\*?=(?:UTF-8'')?"?([^";]+)"?/i.exec(disposition || '')
  return match ? decodeURIComponent(match[1]) : fallback
}

export const labelTemplatesApi = {
  // Plantillas de etiquetas por tipo (CARGO / PALLET)
  getAll: (type) => api.get('/label-templates', { params: type ? { type } : {} }),
  getDefault: (type) => api.get('/label-templates/default', { params: type ? { type } : {} }),
  getById: (id) => api.get(`/label-templates/${id}`),
  // Solo SUPER_USER/ADMIN (CAN_MANAGE_LABEL_TEMPLATE en backend)
  create: (dto) => api.post('/label-templates', dto),
  update: (id, dto) => api.put(`/label-templates/${id}`, dto),
  remove: (id) => api.delete(`/label-templates/${id}`),
}

export const uldLabelsApi = {
  // POST /api/ulds/labels -> { blob, fileName }
  // payload: { ids: [uldId], format: 'PDF' | 'ZPL', templateId?, quantity?, overrides? }
  downloadPallet: async (payload) => {
    const format = (payload?.format || 'PDF').toUpperCase()
    const res = await api.post('/ulds/labels', payload, { responseType: 'blob' })
    const fallback = format === 'ZPL' ? 'PALLET_LABELS.zpl' : 'PALLET_LABELS.pdf'
    return { blob: res.data, fileName: fileNameFrom(res.headers?.['content-disposition'], fallback) }
  },
}

export function downloadBlob(blob, fileName) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = fileName
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}
