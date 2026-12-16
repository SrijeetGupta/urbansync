import React, { useState } from 'react';
import './DeptDashboard.css';
import { grievanceApi, resolveImageUrl } from '../../api/client';

const ALLOWED_IMAGE_TYPES = ['image/jpeg', 'image/png'];
const ALLOWED_IMAGE_EXTENSIONS = ['.jpg', '.jpeg', '.png'];

function DeptDashboard({
  activeSubView, // 'workbench' or 'contractors'
  currentUser,
  grievances,
  contractors,
  onGrievanceMutated,
  onAddContractor,
}) {
  const [statusFilter, setStatusFilter] = useState('All');

  const [selectedContractors, setSelectedContractors] = useState({});
  const [remarksMap, setRemarksMap] = useState({});
  const [resolutionFiles, setResolutionFiles] = useState({});
  const [photoErrors, setPhotoErrors] = useState({});
  const [busyId, setBusyId] = useState('');

  // Add Contractor form state
  const [newContractorName, setNewContractorName] = useState('');
  const [newContractorEmail, setNewContractorEmail] = useState('');
  const [contractorMsg, setContractorMsg] = useState('');
  const [contractorErr, setContractorErr] = useState('');
  const [addingContractor, setAddingContractor] = useState(false);

  const pendingCount = grievances.filter((g) => g.status === 'Submitted').length;
  const activeCount = grievances.filter(
    (g) => g.status === 'Accepted' || g.status === 'In Progress'
  ).length;
  const resolvedCount = grievances.filter((g) => g.status === 'Resolved').length;
  const rejectedCount = grievances.filter((g) => g.status === 'Declined').length;

  const filteredGrievances =
    statusFilter === 'All'
      ? grievances
      : grievances.filter((g) => g.status === statusFilter);

  const handleResolutionPhotoChange = (grievanceId, e) => {
    const file = e.target.files && e.target.files[0];
    if (!file) {
      setResolutionFiles((prev) => ({ ...prev, [grievanceId]: null }));
      setPhotoErrors((prev) => ({ ...prev, [grievanceId]: '' }));
      return;
    }

    const lower = file.name.toLowerCase();
    const validExt = ALLOWED_IMAGE_EXTENSIONS.some((ext) =>
      lower.endsWith(ext)
    );
    const validMime = ALLOWED_IMAGE_TYPES.includes(file.type.toLowerCase());

    if (!validExt || !validMime) {
      e.target.value = '';
      setResolutionFiles((prev) => ({ ...prev, [grievanceId]: null }));
      setPhotoErrors((prev) => ({
        ...prev,
        [grievanceId]: 'Only JPG, JPEG, and PNG images are allowed.',
      }));
      return;
    }

    setPhotoErrors((prev) => ({ ...prev, [grievanceId]: '' }));
    setResolutionFiles((prev) => ({ ...prev, [grievanceId]: file }));
  };

  // Phase 1 -> Phase 2: Accept & Assign Contractor
  const handleAcceptAndAssign = async (item) => {
    const chosenId =
      selectedContractors[item.id] ||
      (contractors[0] ? contractors[0].id : '');

    if (!chosenId) {
      alert('Please select a contractor before accepting.');
      return;
    }

    const remarkText = (remarksMap[item.id] || '').trim();
    if (!remarkText) {
      alert('Please enter an initial department feedback / instruction remark.');
      return;
    }

    setBusyId(item.id);
    try {
      const updated = await grievanceApi.accept(item.id, {
        contractorId: chosenId,
        remark: remarkText,
      });
      await onGrievanceMutated(updated);
      setRemarksMap((prev) => ({ ...prev, [item.id]: '' }));
    } catch (err) {
      alert(err.message || 'Failed to accept grievance.');
    } finally {
      setBusyId('');
    }
  };

  // Phase 1 -> Declined: Reject Complaint
  const handleRejectComplaint = async (item) => {
    const reason = (remarksMap[item.id] || '').trim();
    if (!reason) {
      alert('Please enter a reason in the remarks field before rejecting.');
      return;
    }

    setBusyId(item.id);
    try {
      const updated = await grievanceApi.reject(item.id, { remark: reason });
      await onGrievanceMutated(updated);
      setRemarksMap((prev) => ({ ...prev, [item.id]: '' }));
    } catch (err) {
      alert(err.message || 'Failed to reject grievance.');
    } finally {
      setBusyId('');
    }
  };

  // Phase 2 -> Phase 3: Move to In Progress
  const handleMoveToInProgress = async (item) => {
    const remarkText = (remarksMap[item.id] || '').trim();
    if (!remarkText) {
      alert('Please enter a progress update remark for the citizen.');
      return;
    }

    setBusyId(item.id);
    try {
      const updated = await grievanceApi.markInProgress(item.id, {
        remark: remarkText,
      });
      await onGrievanceMutated(updated);
      setRemarksMap((prev) => ({ ...prev, [item.id]: '' }));
    } catch (err) {
      alert(err.message || 'Failed to mark grievance In Progress.');
    } finally {
      setBusyId('');
    }
  };

  // Phase 3 -> Phase 4: Upload Proof Photo & Mark Resolved
  const handleMarkResolved = async (item) => {
    const proofFile = resolutionFiles[item.id];
    if (!proofFile) {
      alert(
        'Please upload the final resolution photograph (JPG, JPEG, or PNG) before marking as Resolved.'
      );
      return;
    }

    const closingRemark =
      (remarksMap[item.id] || '').trim() ||
      'Pothole filled, compacted, and road surface restored.';

    const formData = new FormData();
    formData.append('image', proofFile);
    formData.append('remark', closingRemark);

    setBusyId(item.id);
    try {
      const updated = await grievanceApi.resolveMultipart(item.id, formData);
      await onGrievanceMutated(updated);
      setRemarksMap((prev) => ({ ...prev, [item.id]: '' }));
      setResolutionFiles((prev) => ({ ...prev, [item.id]: null }));
    } catch (err) {
      alert(err.message || 'Failed to resolve grievance.');
    } finally {
      setBusyId('');
    }
  };

  const handleAddContractorSubmit = async (e) => {
    e.preventDefault();
    setContractorErr('');
    setContractorMsg('');

    const cleanName = newContractorName.trim();
    const cleanEmail = newContractorEmail.trim().toLowerCase();
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

    if (!cleanName) {
      setContractorErr('Please enter the contractor organization name.');
      return;
    }
    if (!emailRegex.test(cleanEmail)) {
      setContractorErr('Please enter a valid contractor email address.');
      return;
    }

    setAddingContractor(true);
    try {
      await onAddContractor({ name: cleanName, email: cleanEmail });
      setNewContractorName('');
      setNewContractorEmail('');
      setContractorMsg(
        `Contractor "${cleanName}" added and is now available in the Workbench dropdown.`
      );
    } catch (err) {
      setContractorErr(err.message || 'Failed to add contractor.');
    } finally {
      setAddingContractor(false);
    }
  };

  return (
    <main id="main-content" className="dept-page-wrapper">
      <div className="container dept-container">
        {activeSubView === 'contractors' ? (
          <div className="contractors-grid">
            <div className="contractor-card-box">
              <h3>Add Empaneled Contractor</h3>
              <p className="contractor-sub">
                Register a road repair contractor. Newly added contractors appear
                immediately in the Department Workbench assignment list.
              </p>

              <form
                onSubmit={handleAddContractorSubmit}
                style={{ display: 'flex', flexDirection: 'column', gap: '14px' }}
              >
                <div className="dept-field">
                  <label>Contractor / Agency Name *</label>
                  <input
                    type="text"
                    placeholder="e.g., Konark Road Builders Pvt. Ltd."
                    value={newContractorName}
                    onChange={(e) => setNewContractorName(e.target.value)}
                    required
                  />
                </div>

                <div className="dept-field">
                  <label>Official Email Address *</label>
                  <input
                    type="email"
                    placeholder="e.g., dispatch@konarkroads.com"
                    value={newContractorEmail}
                    onChange={(e) => setNewContractorEmail(e.target.value)}
                    required
                  />
                </div>

                {contractorErr && (
                  <p className="dept-error-msg">{contractorErr}</p>
                )}
                {contractorMsg && (
                  <p
                    style={{
                      color: '#166534',
                      fontSize: '0.86rem',
                      fontWeight: 700,
                    }}
                  >
                    ✓ {contractorMsg}
                  </p>
                )}

                <div>
                  <button
                    type="submit"
                    className="btn-dept-accept"
                    disabled={addingContractor}
                  >
                    {addingContractor ? 'ADDING...' : '+ ADD CONTRACTOR'}
                  </button>
                </div>
              </form>
            </div>

            <div className="contractor-card-box">
              <h3>Empaneled Contractors ({contractors.length})</h3>
              <p className="contractor-sub">
                Authorized contractors available for restoration work.
              </p>

              <ul className="contractor-list">
                {contractors.map((c) => (
                  <li key={c.id} className="contractor-list-item">
                    <div className="c-name">{c.name}</div>
                    <div className="c-email">Email: {c.email}</div>
                  </li>
                ))}
              </ul>
            </div>
          </div>
        ) : (
          <>
            <div className="dept-header-card">
              <h2>
                {currentUser?.name || 'Department'} — Grievance Workbench
              </h2>
              <p>
                Review incoming citizen reports, inspect AI pothole severity
                scores, assign an empaneled contractor, log phase-by-phase
                feedback, and upload completion proof.
              </p>

              <div className="dept-stats-grid">
                <div className="stat-tile">
                  <div className="stat-count">{pendingCount}</div>
                  <div className="stat-label">Pending Review</div>
                </div>
                <div className="stat-tile">
                  <div className="stat-count">{activeCount}</div>
                  <div className="stat-label">Active Repairs</div>
                </div>
                <div className="stat-tile">
                  <div className="stat-count">{resolvedCount}</div>
                  <div className="stat-label">Surface Restored</div>
                </div>
                <div className="stat-tile">
                  <div className="stat-count">{rejectedCount}</div>
                  <div className="stat-label">Rejected</div>
                </div>
              </div>
            </div>

            <div className="dept-filter-bar">
              {[
                { key: 'All', label: `All (${grievances.length})` },
                { key: 'Submitted', label: `Pending Review (${pendingCount})` },
                { key: 'Accepted', label: 'Contractor Mobilized' },
                { key: 'In Progress', label: 'Restoration Underway' },
                { key: 'Resolved', label: `Resolved (${resolvedCount})` },
                { key: 'Declined', label: `Rejected (${rejectedCount})` },
              ].map((tab) => (
                <button
                  key={tab.key}
                  type="button"
                  className={`filter-pill-btn ${
                    statusFilter === tab.key ? 'active' : ''
                  }`}
                  onClick={() => setStatusFilter(tab.key)}
                >
                  {tab.label}
                </button>
              ))}
            </div>

            <div className="dept-cards-list">
              {filteredGrievances.length === 0 ? (
                <div className="dept-grievance-card">
                  <p style={{ color: '#64748b' }}>
                    No grievances in this category.
                  </p>
                </div>
              ) : (
                filteredGrievances.map((item) => {
                  const displayPhoto =
                    item.status === 'Resolved' && item.resolutionPhoto
                      ? resolveImageUrl(item.resolutionPhoto)
                      : resolveImageUrl(item.beforePhoto);
                  const isBusy = busyId === item.id;

                  return (
                    <div key={item.id} className="dept-grievance-card">
                      <div className="dept-card-top">
                        <div>
                          <div className="dept-card-id">
                            {item.id} &bull; {item.category}
                          </div>
                          <div className="dept-card-meta">
                            {item.departmentName} &bull; Lodged:{' '}
                            {item.submittedDate} &bull; Last Updated:{' '}
                            {item.updatedDate}
                          </div>
                        </div>
                        <span
                          className={`dept-status-badge ${item.status
                            .toLowerCase()
                            .replace(/\s+/g, '-')}`}
                        >
                          {item.status}
                        </span>
                      </div>

                      <div className="dept-body-grid">
                        <div className="dept-info-block">
                          <p>
                            <b>Citizen:</b> {item.citizenName}
                          </p>
                          <p>
                            <b>Location:</b> {item.location}
                          </p>
                          {item.coordinates && (
                            <p>
                              <b>Coordinates:</b> {item.coordinates}
                            </p>
                          )}
                          <p>
                            <b>Description:</b> {item.description}
                          </p>
                          {item.aiEvaluated ? (
                            <p>
                              <b>AI Pothole Assessment:</b> Severity{' '}
                              {item.aiSeverityLevel} (Score: {item.aiScore}/100,
                              Potholes: {item.aiPotholeCount})
                            </p>
                          ) : (
                            item.aiMessage && (
                              <p>
                                <b>AI Status:</b> {item.aiMessage}
                              </p>
                            )
                          )}
                          {item.contractorName && (
                            <p>
                              <b>Assigned Contractor:</b> {item.contractorName}{' '}
                              ({item.contractorEmail || 'Empaneled Contractor'})
                            </p>
                          )}
                          <p>
                            <b>Latest Department Feedback:</b> {item.deptRemarks}
                          </p>
                        </div>

                        <div className="dept-photo-box">
                          <span>
                            {item.status === 'Resolved' && item.resolutionPhoto
                              ? 'Verified Resolution Photo'
                              : 'Citizen Site Photo'}
                          </span>
                          {displayPhoto ? (
                            <img src={displayPhoto} alt="Grievance evidence" />
                          ) : (
                            <p style={{ color: '#64748b', fontSize: '0.84rem' }}>
                              No photo attached
                            </p>
                          )}
                        </div>
                      </div>

                      {item.status === 'Submitted' && (
                        <div className="dept-action-panel">
                          <h4>
                            Step 1: Review Complaint &amp; Assign Contractor
                          </h4>
                          <div className="dept-form-row">
                            <div className="dept-field">
                              <label>Select Contractor *</label>
                              <select
                                value={
                                  selectedContractors[item.id] ||
                                  (contractors[0] ? contractors[0].id : '')
                                }
                                onChange={(e) =>
                                  setSelectedContractors((prev) => ({
                                    ...prev,
                                    [item.id]: e.target.value,
                                  }))
                                }
                              >
                                {contractors.map((c) => (
                                  <option key={c.id} value={c.id}>
                                    {c.name} ({c.email})
                                  </option>
                                ))}
                              </select>
                            </div>

                            <div className="dept-field">
                              <label>
                                Department Feedback / Rejection Reason *
                              </label>
                              <input
                                type="text"
                                placeholder="Enter mobilization note or rejection reason..."
                                value={remarksMap[item.id] || ''}
                                onChange={(e) =>
                                  setRemarksMap((prev) => ({
                                    ...prev,
                                    [item.id]: e.target.value,
                                  }))
                                }
                              />
                            </div>
                          </div>

                          <div className="dept-btn-row">
                            <button
                              type="button"
                              className="btn-dept-accept"
                              disabled={isBusy}
                              onClick={() => handleAcceptAndAssign(item)}
                            >
                              {isBusy
                                ? 'SAVING...'
                                : '✓ ACCEPT & MOBILIZE CONTRACTOR'}
                            </button>
                            <button
                              type="button"
                              className="btn-dept-reject"
                              disabled={isBusy}
                              onClick={() => handleRejectComplaint(item)}
                            >
                              ✕ REJECT COMPLAINT
                            </button>
                          </div>
                        </div>
                      )}

                      {item.status === 'Accepted' && (
                        <div className="dept-action-panel">
                          <h4>
                            Step 2: Log Field Progress (Restoration Underway)
                          </h4>
                          <div className="dept-field">
                            <label>Progress Feedback for Citizen *</label>
                            <input
                              type="text"
                              placeholder="e.g., Crew arrived on site; asphalt cutting and base leveling started."
                              value={remarksMap[item.id] || ''}
                              onChange={(e) =>
                                setRemarksMap((prev) => ({
                                  ...prev,
                                  [item.id]: e.target.value,
                                }))
                              }
                            />
                          </div>
                          <div className="dept-btn-row">
                            <button
                              type="button"
                              className="btn-dept-progress"
                              disabled={isBusy}
                              onClick={() => handleMoveToInProgress(item)}
                            >
                              {isBusy
                                ? 'UPDATING...'
                                : 'MARK RESTORATION UNDERWAY'}
                            </button>
                          </div>
                        </div>
                      )}

                      {item.status === 'In Progress' && (
                        <div className="dept-action-panel">
                          <h4>
                            Step 3: Upload Resolution Proof &amp; Complete
                            Grievance
                          </h4>
                          <div className="dept-form-row">
                            <div className="dept-field">
                              <label>
                                Upload Restored Site Photo (JPG, JPEG, PNG) *
                              </label>
                              <input
                                type="file"
                                accept=".jpg,.jpeg,.png,image/jpeg,image/png"
                                onChange={(e) =>
                                  handleResolutionPhotoChange(item.id, e)
                                }
                              />
                              {photoErrors[item.id] && (
                                <span className="dept-error-msg">
                                  {photoErrors[item.id]}
                                </span>
                              )}
                            </div>

                            <div className="dept-field">
                              <label>Final Completion Feedback *</label>
                              <input
                                type="text"
                                placeholder="e.g., Hot-mix asphalt patch completed and road reopened."
                                value={remarksMap[item.id] || ''}
                                onChange={(e) =>
                                  setRemarksMap((prev) => ({
                                    ...prev,
                                    [item.id]: e.target.value,
                                  }))
                                }
                              />
                            </div>
                          </div>

                          <div className="dept-btn-row">
                            <button
                              type="button"
                              className="btn-dept-resolve"
                              disabled={isBusy}
                              onClick={() => handleMarkResolved(item)}
                            >
                              {isBusy
                                ? 'UPLOADING...'
                                : '✓ UPLOAD PROOF & MARK SURFACE RESTORED'}
                            </button>
                          </div>
                        </div>
                      )}

                      {item.status === 'Resolved' && (
                        <div className="dept-resolved-summary">
                          ✓ <strong>Surface Restored</strong> on{' '}
                          {item.updatedDate} — Completion proof uploaded and
                          visible on the Citizen Tracking portal.
                        </div>
                      )}

                      {item.status === 'Declined' && (
                        <div className="dept-rejected-summary">
                          ✕ <strong>Complaint Rejected</strong> on{' '}
                          {item.updatedDate} — Reason: {item.deptRemarks}
                        </div>
                      )}
                    </div>
                  );
                })
              )}
            </div>
          </>
        )}
      </div>
    </main>
  );
}

export default DeptDashboard;
