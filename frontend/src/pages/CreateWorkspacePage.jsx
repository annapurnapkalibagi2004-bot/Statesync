import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import AppLayout from '../layouts/AppLayout';
import { workspaceService } from '../services/workspaceService';

export default function CreateWorkspacePage() {
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [category, setCategory] = useState('Engineering');
  const [workflowStage, setWorkflowStage] = useState('PLANNING');
  const [columns, setColumns] = useState(2);
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);
  const navigate = useNavigate();

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSaving(true);
    try {
      const ws = await workspaceService.create({
        title,
        description,
        category,
        workflowStage,
        layoutConfig: JSON.stringify({ columns: Number(columns), theme: 'light' }),
      });
      navigate(`/workspaces/${ws.id}/edit`);
    } catch (err) {
      setError(err.response?.data?.message || 'Could not create workspace. Ensure you are online.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <AppLayout title="Create New Workspace">
      <div className="row justify-content-center">
        <div className="col-lg-8">
          <div className="card border-0 shadow-sm rounded-4">
            <div className="card-body p-4 p-md-5">
              <h4 className="fw-bold mb-1">Initialize Persistent Workspace</h4>
              <p className="text-muted small mb-4">
                Your workspace automatically initializes live state capture, version snapshots, and offline IndexedDB backup.
              </p>

              {error && <div className="alert alert-danger">{error}</div>}

              <form onSubmit={handleSubmit}>
                <div className="mb-3">
                  <label className="form-label fw-semibold">Workspace Title</label>
                  <input
                    type="text"
                    className="form-control"
                    placeholder="e.g., E-Commerce Checkout Redesign"
                    value={title}
                    onChange={(e) => setTitle(e.target.value)}
                    required
                  />
                </div>

                <div className="mb-3">
                  <label className="form-label fw-semibold">Description</label>
                  <textarea
                    className="form-control"
                    rows={3}
                    placeholder="Outline workflow goals, deliverables, or project notes..."
                    value={description}
                    onChange={(e) => setDescription(e.target.value)}
                  />
                </div>

                <div className="row g-3 mb-4">
                  <div className="col-md-4">
                    <label className="form-label fw-semibold">Category</label>
                    <select className="form-select" value={category} onChange={(e) => setCategory(e.target.value)}>
                      <option value="Engineering">Engineering</option>
                      <option value="Product">Product</option>
                      <option value="Design">Design</option>
                      <option value="Marketing">Marketing</option>
                      <option value="Finance">Finance</option>
                      <option value="General">General</option>
                    </select>
                  </div>

                  <div className="col-md-4">
                    <label className="form-label fw-semibold">Initial Workflow Stage</label>
                    <select
                      className="form-select"
                      value={workflowStage}
                      onChange={(e) => setWorkflowStage(e.target.value)}
                    >
                      <option value="PLANNING">Planning</option>
                      <option value="DESIGN">Design</option>
                      <option value="IMPLEMENTATION">Implementation</option>
                      <option value="REVIEW">Review</option>
                      <option value="COMPLETED">Completed</option>
                    </select>
                  </div>

                  <div className="col-md-4">
                    <label className="form-label fw-semibold">Dashboard Layout</label>
                    <select className="form-select" value={columns} onChange={(e) => setColumns(e.target.value)}>
                      <option value={2}>2-Column Grid</option>
                      <option value={3}>3-Column Grid</option>
                      <option value={1}>Single Column</option>
                    </select>
                  </div>
                </div>

                <div className="d-flex justify-content-end gap-2">
                  <button type="button" className="btn btn-light" onClick={() => navigate('/dashboard')}>
                    Cancel
                  </button>
                  <button type="submit" className="btn btn-primary px-4" disabled={saving}>
                    {saving ? 'Creating...' : 'Create & Open Editor'}
                  </button>
                </div>
              </form>
            </div>
          </div>
        </div>
      </div>
    </AppLayout>
  );
}
