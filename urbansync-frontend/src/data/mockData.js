export const INITIAL_USERS = [
  {
    id: 'USR-101',
    role: 'user',
    name: 'Aarav Sharma',
    email: 'citizen@urbansync.com',
    contact: '+919876543210',
    address: 'Plot 42, Saheed Nagar, Bhubaneswar',
    password: 'user1234',
  },
  {
    id: 'DEPT-201',
    role: 'department',
    name: 'Roads & Pothole Maintenance Division',
    email: 'roads.dept@urbansync.com',
    contact: '+916742531100',
    address: 'BMC Engineering Wing, Unit-4, Bhubaneswar',
    password: 'dept1234',
  },
  {
    id: 'ADM-001',
    role: 'admin',
    name: 'System Administrator',
    email: 'admin@urbansync.com',
    contact: '+916742530001',
    address: 'UrbanSync Central Control Cell, Bhubaneswar',
    password: 'admin1234',
  },
];

export const INITIAL_GRIEVANCES = [
  {
    id: 'URB-2026-1001',
    citizenId: 'USR-101',
    citizenName: 'Aarav Sharma',
    citizenContact: '+919876543210',
    category: 'Road Potholes',
    location: 'Janpath Road, Near Ram Mandir Square, Ward 34',
    landmark: 'Opposite Reliance Trends',
    description:
      'Deep twin potholes in the middle lane causing heavy traffic slowdown and two-wheeler skids.',
    beforePhoto:
      'https://images.unsplash.com/photo-1515162816999-a0c47dc192f7?auto=format&fit=crop&w=800&q=80',
    status: 'In Progress', // 'Submitted' | 'Accepted' | 'In Progress' | 'Resolved' | 'Declined'
    contractorName: 'Kalinga Roadways & Infra Pvt. Ltd.',
    contractorContact: '+919437011223',
    deptRemarks: 'Site inspected. Bitumen patching crew assigned.',
    resolutionPhoto: '',
    submittedDate: '2026-12-05',
    updatedDate: '2026-12-07',
  },
  {
    id: 'URB-2026-1002',
    citizenId: 'USR-101',
    citizenName: 'Aarav Sharma',
    citizenContact: '+919876543210',
    category: 'Waterlogged Pits',
    location: 'Jaydev Vihar Main Stretch, Ward 26',
    landmark: 'Near Biju Patnaik College Gate',
    description:
      'Wide waterlogged crater on the left service lane hidden during evening hours.',
    beforePhoto:
      'https://images.unsplash.com/photo-1541888946425-d81bb19240f5?auto=format&fit=crop&w=800&q=80',
    status: 'Resolved',
    contractorName: 'Odisha Civic Asphalt Works',
    contractorContact: '+919861099887',
    deptRemarks: 'Pothole filled, leveled, and compacted. Verified on-site.',
    resolutionPhoto:
      'https://images.unsplash.com/photo-1449824913935-59a10b8d2000?auto=format&fit=crop&w=800&q=80',
    submittedDate: '2026-11-28',
    updatedDate: '2026-12-03',
  },
  {
    id: 'URB-2026-1003',
    citizenId: 'USR-102',
    citizenName: 'Priya Mohanty',
    citizenContact: '+919123456780',
    category: 'Damaged Asphalt',
    location: 'Patia Station Road, Ward 03',
    landmark: '200m before KIIT Square',
    description:
      'Crumbled road edge and multiple shallow potholes across a 15-meter stretch.',
    beforePhoto:
      'https://images.unsplash.com/photo-1515162816999-a0c47dc192f7?auto=format&fit=crop&w=800&q=80',
    status: 'Submitted',
    contractorName: '',
    contractorContact: '',
    deptRemarks: 'Awaiting review by Roads & Pothole Maintenance Division.',
    resolutionPhoto: '',
    submittedDate: '2026-12-09',
    updatedDate: '2026-12-09',
  },
];