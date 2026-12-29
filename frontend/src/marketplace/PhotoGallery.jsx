import { useEffect, useRef, useState } from 'react'
import { Camera, ImagePlus, Trash2, Upload, X } from 'lucide-react'
import client, { resolveAssetUrl } from '../api/client.js'
import { notifyToast } from '../ui/DesignSystem.jsx'

const MAX_PHOTOS = 5
const MAX_SIZE_BYTES = 5 * 1024 * 1024
const ALLOWED_TYPES = ['image/jpeg', 'image/jpg', 'image/png', 'image/webp']
const ALLOWED_EXT_RE = /\.(jpe?g|png|webp)$/i

const COPY = {
  en: {
    heading: 'Photos',
    sampleHeading: 'Sample photos',
    count: (n) => `${n} / ${MAX_PHOTOS}`,
    empty: 'No photos added yet.',
    choose: 'Add photo',
    hint: 'JPG, PNG or WebP · Max 5 MB · Up to 5 photos',
    preview: 'Selected photo preview',
    upload: 'Upload photo',
    cancel: 'Cancel',
    uploading: 'Uploading…',
    delete: 'Delete photo',
    deleting: 'Deleting…',
    uploaded: 'Photo uploaded.',
    deleted: 'Photo deleted.',
    limitReached: 'Maximum 5 photos reached. Delete one to add another.',
    wrongType: 'Only JPG, PNG, and WebP photos are allowed.',
    tooLarge: 'File is too large. Maximum size is 5 MB.',
    uploadError: 'Could not upload photo. Please try again.',
    deleteError: 'Could not delete photo. Please try again.',
    openFull: 'Open full photo'
  },
  hi: {
    heading: 'फ़ोटो',
    sampleHeading: 'सैंपल फ़ोटो',
    count: (n) => `${n} / ${MAX_PHOTOS}`,
    empty: 'अभी कोई फ़ोटो नहीं जोड़ी गई है।',
    choose: 'फ़ोटो जोड़ें',
    hint: 'JPG, PNG या WebP · अधिकतम 5 MB · अधिकतम 5 फ़ोटो',
    preview: 'चुनी गई फ़ोटो का पूर्वावलोकन',
    upload: 'फ़ोटो अपलोड करें',
    cancel: 'रद्द करें',
    uploading: 'अपलोड हो रहा है…',
    delete: 'फ़ोटो हटाएँ',
    deleting: 'हटाया जा रहा है…',
    uploaded: 'फ़ोटो अपलोड हो गई।',
    deleted: 'फ़ोटो हटा दी गई।',
    limitReached: 'अधिकतम 5 फ़ोटो जुड़ चुकी हैं। नई जोड़ने के लिए एक हटाएँ।',
    wrongType: 'केवल JPG, PNG और WebP फ़ोटो की अनुमति है।',
    tooLarge: 'फ़ाइल बहुत बड़ी है। अधिकतम आकार 5 MB है।',
    uploadError: 'फ़ोटो अपलोड नहीं हो सकी। कृपया फिर कोशिश करें।',
    deleteError: 'फ़ोटो हटाई नहीं जा सकी। कृपया फिर कोशिश करें।',
    openFull: 'पूरी फ़ोटो देखें'
  }
}

export default function PhotoGallery({ kind, recordId, photos = [], canEdit = false, lang = 'en', onChange }) {
  const c = COPY[lang] || COPY.en
  const isListing = kind === 'listings'
  const basePath = `/api/${isListing ? 'listings' : 'requirements'}/${recordId}/photos`
  const inputRef = useRef(null)

  const [selectedFile, setSelectedFile] = useState(null)
  const [previewUrl, setPreviewUrl] = useState('')
  const [uploading, setUploading] = useState(false)
  const [progress, setProgress] = useState(0)
  const [deletingId, setDeletingId] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!selectedFile) {
      setPreviewUrl('')
      return undefined
    }
    const url = URL.createObjectURL(selectedFile)
    setPreviewUrl(url)
    return () => URL.revokeObjectURL(url)
  }, [selectedFile])

  function resetPicker() {
    setSelectedFile(null)
    setProgress(0)
    if (inputRef.current) inputRef.current.value = ''
  }

  function handleFileChange(event) {
    setError('')
    const file = event.target.files?.[0]
    if (!file) return

    if (photos.length >= MAX_PHOTOS) {
      setError(c.limitReached)
      resetPicker()
      return
    }
    const typeOk = ALLOWED_TYPES.includes((file.type || '').toLowerCase()) || ALLOWED_EXT_RE.test(file.name || '')
    if (!typeOk) {
      setError(c.wrongType)
      resetPicker()
      return
    }
    if (file.size > MAX_SIZE_BYTES) {
      setError(c.tooLarge)
      resetPicker()
      return
    }
    setSelectedFile(file)
  }

  async function handleUpload() {
    if (!selectedFile) return
    setUploading(true)
    setProgress(0)
    setError('')
    try {
      const saved = await client.upload(`${basePath}/upload`, selectedFile, setProgress)
      const next = [...photos, saved]
      if (onChange) onChange(next)
      resetPicker()
      notifyToast('success', c.uploaded)
    } catch (err) {
      const msg = err.message || c.uploadError
      setError(msg)
      notifyToast('error', msg)
    } finally {
      setUploading(false)
    }
  }

  async function handleDelete(photoId) {
    setDeletingId(photoId)
    setError('')
    try {
      await client.delete(`${basePath}/${photoId}`)
      const next = photos.filter(p => p.id !== photoId)
      if (onChange) onChange(next)
      notifyToast('success', c.deleted)
    } catch (err) {
      const msg = err.message || c.deleteError
      setError(msg)
      notifyToast('error', msg)
    } finally {
      setDeletingId(null)
    }
  }

  return (
    <section className="photo-gallery-section" aria-label={isListing ? c.heading : c.sampleHeading}>
      <div className="photo-gallery-header">
        <h3><Camera size={17} aria-hidden="true" /> {isListing ? c.heading : c.sampleHeading}</h3>
        <span className="photo-count-badge">{c.count(photos.length)}</span>
      </div>

      {photos.length === 0 ? (
        <p className="photo-empty">{c.empty}</p>
      ) : (
        <div className="photo-grid">
          {photos.map(photo => {
            const src = resolveAssetUrl(photo.photoUrl)
            return (
              <figure className="photo-tile" key={photo.id}>
                <a href={src} target="_blank" rel="noreferrer" title={c.openFull}>
                  <img src={src} alt={isListing ? c.heading : c.sampleHeading} loading="lazy" />
                </a>
                {canEdit && (
                  <button
                    type="button"
                    className="photo-delete-btn"
                    disabled={deletingId === photo.id}
                    aria-label={c.delete}
                    title={c.delete}
                    onClick={() => handleDelete(photo.id)}
                  >
                    <Trash2 size={15} aria-hidden="true" />
                  </button>
                )}
              </figure>
            )
          })}
        </div>
      )}

      {error && <p className="field-error photo-error" role="alert">{error}</p>}

      {canEdit && (
        <div className="photo-uploader">
          <input
            ref={inputRef}
            type="file"
            accept="image/jpeg,image/png,image/webp"
            className="sr-only"
            id={`photo-input-${kind}-${recordId}`}
            disabled={uploading || photos.length >= MAX_PHOTOS}
            onChange={handleFileChange}
          />
          {!selectedFile && (
            <div className="photo-picker-row">
              <label
                htmlFor={`photo-input-${kind}-${recordId}`}
                className={`button-outline photo-picker-btn${photos.length >= MAX_PHOTOS ? ' disabled' : ''}`}
              >
                <ImagePlus size={17} aria-hidden="true" />
                {c.choose}
              </label>
              <span className="photo-hint">{photos.length >= MAX_PHOTOS ? c.limitReached : c.hint}</span>
            </div>
          )}

          {selectedFile && previewUrl && (
            <div className="photo-preview-card">
              <img src={previewUrl} alt={c.preview} className="photo-preview-img" />
              <div className="photo-preview-meta">
                <strong>{selectedFile.name}</strong>
                <span>{(selectedFile.size / (1024 * 1024)).toFixed(2)} MB</span>
                {uploading && (
                  <div className="photo-progress" role="progressbar" aria-valuenow={progress} aria-valuemin={0} aria-valuemax={100}>
                    <div className="photo-progress-bar" style={{ width: `${progress}%` }} />
                    <span>{c.uploading} {progress}%</span>
                  </div>
                )}
                <div className="photo-preview-actions">
                  <button type="button" className="button-primary" disabled={uploading} onClick={handleUpload}>
                    <Upload size={16} aria-hidden="true" />
                    {uploading ? c.uploading : c.upload}
                  </button>
                  <button type="button" className="button-outline" disabled={uploading} onClick={resetPicker}>
                    <X size={16} aria-hidden="true" />
                    {c.cancel}
                  </button>
                </div>
              </div>
            </div>
          )}
        </div>
      )}
    </section>
  )
}
