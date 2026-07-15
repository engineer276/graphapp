import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Check, ChevronRight, ChevronLeft, Loader2 } from 'lucide-react';
import toast from 'react-hot-toast';
import BasicInfoStep from './BasicInfoStep';
import DefineInputStep from './DefineInputStep';
import ProcessingLogicStep from './ProcessingLogicStep';
import VisualizationScriptStep from './VisualizationScriptStep';
import { contributionAPI } from '../../services/api';

const STEPS = [
  { key: 'basic', title: 'Basic Info', desc: 'Tên, mô tả, category' },
  { key: 'inputs', title: 'Define Input', desc: 'Tham số đầu vào' },
  { key: 'logic', title: 'Processing Logic', desc: 'Viết mã thuật toán' },
  { key: 'viz', title: 'Visualization', desc: 'Màu sắc & hiệu ứng' },
];

const ContributeLayout = () => {
  const navigate = useNavigate();
  const [currentStep, setCurrentStep] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [data, setData] = useState({
    basic: {
      name: '',
      description: '',
      category: 'Shortest Path',
      graphType: 'Directed',
      timeComplexity: '',
      spaceComplexity: ''
    },
    inputs: [
      { name: 'num_nodes', type: 'number', defaultValue: '10', description: 'Số đỉnh' }
    ],
    logic: {
      code: 'function run(graph, params) {\n  // your algorithm here\n  return {};\n}'
    },
    viz: {
      nodeColor: '#3b82f6',
      edgeColor: '#10b981',
      animation: 'pulse',
      speed: 700
    }
  });

  const update = (section, patch) =>
    setData(prev => ({ ...prev, [section]: { ...prev[section], ...patch } }));

  const next = () => setCurrentStep(s => Math.min(STEPS.length - 1, s + 1));
  const back = () => setCurrentStep(s => Math.max(0, s - 1));
  const isLast = currentStep === STEPS.length - 1;

  const renderStep = () => {
    switch (currentStep) {
      case 0:
        return <BasicInfoStep data={data.basic} onChange={(p) => update('basic', p)} />;
      case 1:
        return <DefineInputStep data={data.inputs} onChange={(arr) => setData(prev => ({ ...prev, inputs: arr }))} />;
      case 2:
        return <ProcessingLogicStep data={data.logic} onChange={(p) => update('logic', p)} />;
      case 3:
        return <VisualizationScriptStep data={data.viz} onChange={(p) => update('viz', p)} />;
      default:
        return null;
    }
  };

  const handleSubmit = async () => {
    const payload = {
      name: data.basic.name,
      description: data.basic.description,
      category: data.basic.category,
      timeComplexity: data.basic.timeComplexity,
      spaceComplexity: data.basic.spaceComplexity,
      supportedGraphTypes: [data.basic.graphType.toLowerCase()],
      inputParameters: data.inputs.map((p) => ({
        name: p.name,
        type: p.type,
        description: p.description,
        defaultValue: p.defaultValue,
        required: true,
      })),
      processingLogic: data.logic.code,
      visualizationConfig: {
        nodeColor: data.viz.nodeColor,
        edgeColor: data.viz.edgeColor,
        animation: data.viz.animation,
        speed: data.viz.speed,
      },
      submittedBy: null,
    };

    try {
      setSubmitting(true);
      await contributionAPI.submit(payload);
      toast.success(`Đã đóng góp thuật toán "${data.basic.name || 'unnamed'}" — chờ duyệt`);
      navigate('/');
    } catch (err) {
      toast.error('Gửi thất bại: ' + (err.response?.data?.message || err.message));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="grid lg:grid-cols-4 gap-6">
      {/* Sidebar */}
      <aside className="lg:col-span-1">
        <div className="card">
          <h3 className="font-bold text-lg mb-4">Contribute Algorithm</h3>
          <ol className="space-y-2">
            {STEPS.map((s, i) => (
              <li key={s.key}>
                <button
                  onClick={() => setCurrentStep(i)}
                  className={`w-full flex items-center gap-3 p-3 rounded-lg text-left transition-colors ${
                    i === currentStep ? 'bg-primary-600 text-white' : 'hover:bg-gray-100 text-gray-700'
                  }`}
                >
                  <span className={`w-7 h-7 flex items-center justify-center rounded-full text-sm font-bold ${
                    i === currentStep ? 'bg-white text-primary-600' : 'bg-gray-200 text-gray-600'
                  }`}>
                    {i < currentStep ? <Check className="w-4 h-4" /> : i + 1}
                  </span>
                  <span>
                    <span className="block font-semibold text-sm">{s.title}</span>
                    <span className={`block text-xs ${i === currentStep ? 'text-primary-100' : 'text-gray-500'}`}>
                      {s.desc}
                    </span>
                  </span>
                </button>
              </li>
            ))}
          </ol>
        </div>
      </aside>

      {/* Main */}
      <div className="lg:col-span-3 space-y-6">
        {/* Stepper */}
        <div className="card">
          <div className="flex items-center">
            {STEPS.map((s, i) => (
              <React.Fragment key={s.key}>
                <div className="flex items-center gap-2">
                  <span className={`w-8 h-8 flex items-center justify-center rounded-full font-bold text-sm ${
                    i <= currentStep ? 'bg-primary-600 text-white' : 'bg-gray-200 text-gray-600'
                  }`}>
                    {i < currentStep ? <Check className="w-4 h-4" /> : i + 1}
                  </span>
                  <span className="font-semibold text-sm hidden sm:block">{s.title}</span>
                </div>
                {i < STEPS.length - 1 && (
                  <div className={`flex-1 h-0.5 mx-2 ${i < currentStep ? 'bg-primary-600' : 'bg-gray-200'}`} />
                )}
              </React.Fragment>
            ))}
          </div>
        </div>

        {/* Step content */}
        {renderStep()}

        {/* Nav */}
        <div className="flex justify-between">
          <button
            onClick={back}
            disabled={currentStep === 0}
            className="btn-secondary flex items-center gap-2 disabled:opacity-50"
          >
            <ChevronLeft className="w-4 h-4" /> Back
          </button>
          {isLast ? (
            <button onClick={handleSubmit} disabled={submitting} className="btn-primary flex items-center gap-2 disabled:opacity-50">
              {submitting ? <Loader2 className="w-4 h-4 animate-spin" /> : <ChevronRight className="w-4 h-4" />}
              {submitting ? 'Submitting...' : 'Submit'}
            </button>
          ) : (
            <button onClick={next} className="btn-primary flex items-center gap-2">
              Next <ChevronRight className="w-4 h-4" />
            </button>
          )}
        </div>
      </div>
    </div>
  );
};

export default ContributeLayout;
