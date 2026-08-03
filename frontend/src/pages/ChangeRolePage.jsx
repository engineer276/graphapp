import { useState, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { ArrowLeft, Upload, FileText, Loader2, CheckCircle, AlertCircle } from 'lucide-react';
import toast from 'react-hot-toast';
import { useAuthStore } from '../store/authStore';
import { profileAPI } from '../services/api';
import api from '../services/api';
import NotificationBell from '../components/NotificationBell';

const MAX_FILE_SIZE = 5 * 1024 * 1024; // 5MB

export default function ChangeRolePage() {
  const { user } = useAuthStore();
  const navigate = useNavigate();
  const fileInputRef = useRef(null);

  const [reason, setReason] = useState('');
  const [selectedFile, setSelectedFile] = useState(null);
  const [fileError, setFileError] = useState('');
  const [uploading, setUploading] = useState(false);
  const [submitted, setSubmitted] = useState(false);

  function validateFile(file) {
    if (!file) return 'Please select a file';
    if (file.type !== 'application/pdf') return 'Only PDF files are allowed';
    if (file.size > MAX_FILE_SIZE) return 'File size must be under 5MB';
    return '';
  }

  function handleFileChange(e) {
    const file = e.target.files?.[0];
    if (!file) {
      setSelectedFile(null);
      setFileError('');
      return;
    }
    const err = validateFile(file);
    if (err) {
      setSelectedFile(null);
      setFileError(err);
      if (fileInputRef.current) fileInputRef.current.value = '';
    } else {
      setSelectedFile(file);
      setFileError('');
    }
  }

  async function handleSubmit(e) {
    e.preventDefault();

    if (!reason.trim()) {
      toast.error('Please provide a reason for the upgrade request');
      return;
    }

    if (!selectedFile) {
      toast.error('Please upload your CV (PDF)');
      return;
    }

    setUploading(true);
    try {
      // 1. Upload CV
      const formData = new FormData();
      formData.append('file', selectedFile);
      const uploadRes = await api.post('/user/upload-cv', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      const cvFileName = uploadRes.data.filename;

      // 2. Submit upgrade request with reason and cvFilePath
      await profileAPI.requestUpgrade({
        reason: reason.trim(),
        cvFilePath: cvFileName,
      });

      setSubmitted(true);
      toast.success('Your upgrade request has been submitted');
    } catch (err) {
      const msg = err?.response?.data?.error || err?.response?.data?.message || 'Failed to submit request';
      toast.error(msg);
    } finally {
      setUploading(false);
    }
  }

  if (submitted) {
    return (
      <div className="min-h-screen bg-[#0B0E14]">
        <main className="mx-auto flex max-w-lg flex-col items-center justify-center px-4 py-24 text-center">
          <div className="mb-6 flex h-16 w-16 items-center justify-center rounded-full bg-emerald-500/20">
            <CheckCircle className="h-8 w-8 text-emerald-400" />
          </div>
          <h1 className="text-2xl font-bold text-[#E8EDF5]">Request Submitted</h1>
          <p className="mt-3 text-[#6B7280]">
            Your role upgrade request has been submitted successfully. An administrator will review
            your application and CV. You will be notified when a decision is made.
          </p>
          <button
            type="button"
            onClick={() => navigate('/user/profile')}
            className="mt-8 flex items-center gap-2 rounded-lg bg-[#6366F1] px-6 py-2.5 text-sm font-medium text-white transition-colors hover:bg-[#4F46E5]"
          >
            <ArrowLeft className="h-4 w-4" />
            Back to Profile
          </button>
        </main>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-[#0B0E14]">
      <header className="border-b border-[#1E2330] bg-[#0B0E14]/95 backdrop-blur">
        <div className="mx-auto flex h-16 max-w-2xl items-center justify-between px-4">
          <button
            type="button"
            onClick={() => navigate('/user/profile')}
            className="flex items-center gap-2 text-sm text-[#6B7280] transition-colors hover:text-[#E8EDF5]"
          >
            <ArrowLeft className="h-4 w-4" />
            Back
          </button>
          <h1 className="text-lg font-semibold text-[#E8EDF5]">Change Role</h1>
          <div className="[&_button]:text-gray-400 [&_button]:hover:text-gray-100 [&_button]:hover:bg-white/10">
            <NotificationBell />
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-2xl px-4 py-8">
        <div className="rounded-xl border border-[#1E2330] bg-[#11161E] p-6">
          <h2 className="mb-6 text-lg font-semibold text-[#E8EDF5]">Become a Contributor</h2>

          <form onSubmit={handleSubmit} className="space-y-5">
            {/* User Name (read-only) */}
            <div>
              <label className="mb-1.5 block text-sm font-medium text-[#9CA3AF]">Name</label>
              <input
                type="text"
                value={user?.name || ''}
                readOnly
                className="w-full rounded-lg border border-[#1E2330] bg-[#0B0E14]/50 px-3 py-2.5 text-sm text-[#6B7280] outline-none"
              />
            </div>

            {/* Email (read-only) */}
            <div>
              <label className="mb-1.5 block text-sm font-medium text-[#9CA3AF]">Email</label>
              <input
                type="email"
                value={user?.email || ''}
                readOnly
                className="w-full rounded-lg border border-[#1E2330] bg-[#0B0E14]/50 px-3 py-2.5 text-sm text-[#6B7280] outline-none"
              />
            </div>

            {/* Reason */}
            <div>
              <label className="mb-1.5 block text-sm font-medium text-[#9CA3AF]">
                Why do you want to become a contributor?
              </label>
              <textarea
                value={reason}
                onChange={(e) => setReason(e.target.value)}
                rows={4}
                placeholder="Describe your experience with graph algorithms and why you'd like to contribute..."
                className="w-full rounded-lg border border-[#1E2330] bg-[#0B0E14] px-3 py-2.5 text-sm text-[#E8EDF5] placeholder-[#6B7280] outline-none transition-colors focus:border-[#6366F1] focus:ring-1 focus:ring-[#6366F1]/50"
              />
            </div>

            {/* CV Upload */}
            <div>
              <label className="mb-1.5 block text-sm font-medium text-[#9CA3AF]">
                Upload CV (PDF only, max 5MB)
              </label>
              <div
                onClick={() => fileInputRef.current?.click()}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') fileInputRef.current?.click();
                }}
                role="button"
                tabIndex={0}
                className="flex cursor-pointer flex-col items-center justify-center rounded-lg border-2 border-dashed border-[#1E2330] bg-[#0B0E14] px-4 py-8 transition-colors hover:border-[#6366F1]/50"
              >
                {selectedFile ? (
                  <>
                    <FileText className="mb-2 h-8 w-8 text-[#6366F1]" />
                    <p className="text-sm font-medium text-[#E8EDF5]">{selectedFile.name}</p>
                    <p className="mt-1 text-xs text-[#6B7280]">
                      {(selectedFile.size / 1024 / 1024).toFixed(2)} MB
                    </p>
                  </>
                ) : (
                  <>
                    <Upload className="mb-2 h-8 w-8 text-[#6B7280]" />
                    <p className="text-sm text-[#6B7280]">
                      Click to upload or drag and drop
                    </p>
                    <p className="mt-1 text-xs text-[#6B7280]">PDF only, up to 5MB</p>
                  </>
                )}
              </div>
              <input
                ref={fileInputRef}
                type="file"
                accept="application/pdf"
                onChange={handleFileChange}
                className="hidden"
              />
              {fileError && (
                <p className="mt-1.5 flex items-center gap-1 text-xs text-red-400">
                  <AlertCircle className="h-3 w-3" />
                  {fileError}
                </p>
              )}
            </div>

            {/* Submit */}
            <button
              type="submit"
              disabled={uploading}
              className="flex w-full items-center justify-center gap-2 rounded-lg bg-[#6366F1] px-4 py-2.5 text-sm font-medium text-white transition-colors hover:bg-[#4F46E5] disabled:cursor-not-allowed disabled:opacity-50"
            >
              {uploading ? (
                <>
                  <Loader2 className="h-4 w-4 animate-spin" />
                  Submitting...
                </>
              ) : (
                'Submit Request'
              )}
            </button>
          </form>
        </div>
      </main>
    </div>
  );
}
