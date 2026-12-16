import React, { useState, useEffect, useCallback } from 'react';
import './ViewStatus.css';
import { grievanceApi, resolveImageUrl } from '../../api/client';

const FOUR_PHASES = [
  {
    key: 'Submitted',
    title: '1. Complaint Lodged',
    caption: 'Grievance report & site photo logged',
  },
  {
    key: 'Accepted',
    title: '2. Contractor Mobilized',
    caption: 'Authorized contractor assigned',
  },
  {
    key: 'In Progress',
    title: '3. Restoration Underway',
    caption: 'Field repair & restoration active',
  },
  {
    key: 'Resolved',
    title: '4. Surface Restored',
    caption: 'Repair completed with proof photo',
  },
];

function ViewStatus({ initialTrackId, trackNonce }) {
  const [queryId, setQueryId] = useState(initialTrackId || '');
  const [activeRecord, setActiveRecord] = useState(null);
  const [searchedOnce, setSearchedOnce] = useState(false);
  const [loading, setLoading] = useState(false);

  const fetchGrievance = useCallback(async (targetId) => {
    const clean = (targetId || '').trim().toUpperCase();
    if (!clean) {
      setActiveRecord(null);
      return;
    }
    setLoading(true);
    setSearchedOnce(true);
    try {
      const record = await grievanceApi.trackById(clean);
      setActiveRecord(record);
    } catch {
      setActiveRecord(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (initialTrackId) {
      setQueryId(initialTrackId);
      fetchGrievance(initialTrackId);
    }
  }, [initialTrackId, trackNonce, fetchGrievance]);

  const handleSearch = (e) => {
    e.preventDefault();
    fetchGrievance(queryId);
  };

  const getCurrentPhaseIndex = (status) => {
    if (status === 'Submitted') return 0;
    if (status === 'Accepted') return 1;
    if (status === 'In Progress') return 2;
    if (status === 'Resolved') return 3;
    return -1;
  };

  const currentPhaseIdx = activeRecord
    ? getCurrentPhaseIndex(activeRecord.status)
    : -1;

  return (
    <main id="main-content" className="tracking-page-wrapper">
      <div className="container tracking-container">
        <div className="tracking-search-card">
          <h2>Track Grievance Status</h2>
          <p className="tracking-subtext">
            Enter your Registration ID to follow all four restoration phases,
            AI pothole assessment, contractor assignment, and final resolution
            photo.
          </p>

          <form className="tracking-form" onSubmit={handleSearch}>
            <input
              type="text"
              placeholder="Enter Grievance ID (e.g., URB-2026-1001)"
              value={queryId}
              onChange={(e) => setQueryId(e.target.value)}
              required
            />
            <button
              type="submit"
              className="btn-track-search"
              disabled={loading}
            >
              {loading ? 'SEARCHING...' : 'TRACK GRIEVANCE'}
            </button>
          </form>
        </div>

        {!loading && searchedOnce && !activeRecord && (
          <div className="not-found-box">
            <strong>No Grievance Found:</strong> No record matched{' '}
            <b>{queryId}</b>. Please verify the Registration ID and try again.
          </div>
        )}

        {activeRecord && (
          <div className="tracking-result-card">
            <div className="result-top-bar">
              <div>
                <div className="result-id-title">
                  Grievance ID: {activeRecord.id}
                </div>
                <div className="result-date">
                  Lodged on: {activeRecord.submittedDate} &bull; Last Updated:{' '}
                  {activeRecord.updatedDate}
                </div>
              </div>

              <span
                className={`status-pill ${activeRecord.status
                  .toLowerCase()
                  .replace(/\s+/g, '-')}`}
              >
                {activeRecord.status}
              </span>
            </div>

            {activeRecord.status === 'Declined' ? (
              <div className="declined-banner">
                <strong>Grievance Declined:</strong>{' '}
                {activeRecord.deptRemarks ||
                  'This report was declined after review by the department.'}
              </div>
            ) : (
              <div className="phase-stepper">
                {FOUR_PHASES.map((phase, idx) => {
                  const isCompleted =
                    activeRecord.status === 'Resolved' || idx < currentPhaseIdx;
                  const isCurrent =
                    activeRecord.status !== 'Resolved' &&
                    idx === currentPhaseIdx;

                  return (
                    <div
                      key={phase.key}
                      className={`phase-step ${
                        isCompleted ? 'completed' : ''
                      } ${isCurrent ? 'current' : ''}`}
                    >
                      <div className="phase-badge">
                        {isCompleted ? '✓' : idx + 1}
                      </div>
                      <div className="phase-title">{phase.title}</div>
                      <div className="phase-caption">{phase.caption}</div>
                    </div>
                  );
                })}
              </div>
            )}

            <div className="details-two-col">
              <div className="detail-box">
                <h4>Grievance &amp; Location Details</h4>
                <p>
                  <b>Department:</b> {activeRecord.departmentName}
                </p>
                <p>
                  <b>Issue Type:</b> {activeRecord.category}
                </p>
                <p>
                  <b>Citizen:</b> {activeRecord.citizenName}
                </p>
                <p>
                  <b>Location:</b> {activeRecord.location}
                </p>
                {activeRecord.coordinates && (
                  <p>
                    <b>Coordinates:</b> {activeRecord.coordinates}
                  </p>
                )}
                <p>
                  <b>Description:</b> {activeRecord.description}
                </p>
                {activeRecord.aiEvaluated ? (
                  <p>
                    <b>AI Pothole Assessment:</b> Severity{' '}
                    {activeRecord.aiSeverityLevel} (Score:{' '}
                    {activeRecord.aiScore}/100, Potholes:{' '}
                    {activeRecord.aiPotholeCount})
                  </p>
                ) : (
                  activeRecord.aiMessage && (
                    <p>
                      <b>AI Assessment Status:</b> {activeRecord.aiMessage}
                    </p>
                  )
                )}
              </div>

              <div className="detail-box">
                <h4>Contractor &amp; Department Updates</h4>
                <p>
                  <b>Assigned Contractor:</b>{' '}
                  {activeRecord.contractorName || 'Pending Assignment'}
                </p>
                {activeRecord.contractorEmail && (
                  <p>
                    <b>Contractor Email:</b> {activeRecord.contractorEmail}
                  </p>
                )}
                <p>
                  <b>Department Remarks:</b>{' '}
                  {activeRecord.deptRemarks || 'Under review'}
                </p>

                {activeRecord.timeline && activeRecord.timeline.length > 0 && (
                  <div
                    style={{
                      marginTop: '12px',
                      borderTop: '1px solid #e2e8f0',
                      paddingTop: '10px',
                    }}
                  >
                    <p
                      style={{
                        fontWeight: 800,
                        color: '#13294b',
                        marginBottom: '6px',
                      }}
                    >
                      Phase Update Log:
                    </p>
                    {activeRecord.timeline.map((entry, i) => (
                      <p
                        key={i}
                        style={{ fontSize: '0.84rem', marginBottom: '5px' }}
                      >
                        <b>{entry.phase}</b> ({entry.timestamp}): {entry.remark}
                      </p>
                    ))}
                  </div>
                )}
              </div>
            </div>

            <div className="photos-comparison-grid">
              <div className="photo-evidence-card">
                <h4>Reported Site Photograph</h4>
                {activeRecord.beforePhoto ? (
                  <img
                    src={resolveImageUrl(activeRecord.beforePhoto)}
                    alt="Reported site before repair"
                  />
                ) : (
                  <div className="no-after-photo">
                    No initial photograph was attached by the citizen.
                  </div>
                )}
              </div>

              <div className="photo-evidence-card">
                <h4>Final Resolution Photograph (Completion Proof)</h4>
                {activeRecord.status === 'Resolved' &&
                activeRecord.resolutionPhoto ? (
                  <img
                    src={resolveImageUrl(activeRecord.resolutionPhoto)}
                    alt="Completed repair"
                  />
                ) : (
                  <div className="no-after-photo">
                    Resolution photograph will appear here once the department
                    completes the repair.
                  </div>
                )}
              </div>
            </div>
          </div>
        )}
      </div>
    </main>
  );
}

export default ViewStatus;
