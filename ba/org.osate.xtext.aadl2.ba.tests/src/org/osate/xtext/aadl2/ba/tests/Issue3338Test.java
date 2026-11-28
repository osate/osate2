/**
 * Copyright (c) 2004-2026 Carnegie Mellon University and others. (see Contributors file).
 * All Rights Reserved.
 *
 * NO WARRANTY. ALL MATERIAL IS FURNISHED ON AN "AS-IS" BASIS. CARNEGIE MELLON UNIVERSITY MAKES NO WARRANTIES OF ANY
 * KIND, EITHER EXPRESSED OR IMPLIED, AS TO ANY MATTER INCLUDING, BUT NOT LIMITED TO, WARRANTY OF FITNESS FOR PURPOSE
 * OR MERCHANTABILITY, EXCLUSIVITY, OR RESULTS OBTAINED FROM USE OF THE MATERIAL. CARNEGIE MELLON UNIVERSITY DOES NOT
 * MAKE ANY WARRANTY OF ANY KIND WITH RESPECT TO FREEDOM FROM PATENT, TRADEMARK, OR COPYRIGHT INFRINGEMENT.
 *
 * This program and the accompanying materials are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 * SPDX-License-Identifier: EPL-2.0
 *
 * Created, in part, with funding and support from the United States Government. (see Acknowledgments file).
 *
 * This program includes and/or can make use of certain third party source code, object code, documentation and other
 * files ("Third Party Software"). The Third Party Software that is used by this program is dependent upon your system
 * configuration. By using this program, You agree to comply with any and all relevant Third Party Software terms and
 * conditions contained in any such Third Party Software or separate license file distributed with such Third Party
 * Software. The parties who own the Third Party Software ("Third Party Licensors") are intended third party benefici-
 * aries to this license with respect to the terms applicable to their Third Party Software. Third Party Software li-
 * censes only apply to the Third Party Software and not any other portion of this program or this program as a whole.
 */
package org.osate.xtext.aadl2.ba.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.eclipse.xtext.EcoreUtil2;
import org.eclipse.xtext.testing.InjectWith;
import org.eclipse.xtext.testing.XtextRunner;
import org.eclipse.xtext.testing.validation.ValidationTestHelper;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.osate.aadl2.AadlPackage;
import org.osate.aadl2.PropertySet;
import org.osate.annexsupport.AnnexUtil;
import org.osate.ba.aadlba.BehaviorAnnex;
import org.osate.ba.aadlba.DataRepresentation;
import org.osate.ba.aadlba.LowerBound;
import org.osate.ba.aadlba.PropertyReference;
import org.osate.ba.aadlba.UpperBound;
import org.osate.ba.utils.AadlBaUtils;
import org.osate.testsupport.TestHelper;
import org.osate.xtext.aadl2.ba.util.BehaviorAnnexUtil;

import com.google.inject.Inject;
import com.itemis.xtext.testing.XtextTest;

@RunWith(XtextRunner.class)
@InjectWith(BehaviorAnnexEmbeddedInjectorProvider.class)
public class Issue3338Test extends XtextTest {
	private static final String MODELS = "org.osate.xtext.aadl2.ba.tests/models/issue3338/";

	@Inject
	private TestHelper<AadlPackage> helper;
	@Inject
	private ValidationTestHelper validation;

	@Test
	public void translatesRangeBoundsSymbolicallyWithoutErrors() {
		var model = helper.parseFile(MODELS + "Issue3338.aadl", MODELS + "RangeProperties.aadl");
		var propertySet = model.getPublicSection().getImportedUnits().stream().filter(PropertySet.class::isInstance)
				.map(PropertySet.class::cast).findFirst().orElseThrow();
		validation.assertNoIssues(propertySet);

		var subclause = AnnexUtil.getAllDefaultAnnexSubclauses(model).getFirst();
		BehaviorAnnex strict;
		var output = new ByteArrayOutputStream();
		var originalErr = System.err;
		try (var capture = new PrintStream(output, true, StandardCharsets.UTF_8)) {
			System.setErr(capture);
			// Validation translates and caches the strict annex on its first use.
			validation.assertNoIssues(model);
			strict = BehaviorAnnexUtil.getStrictModel(subclause);
		} finally {
			System.setErr(originalErr);
		}
		assertEquals("", output.toString(StandardCharsets.UTF_8));

		var references = EcoreUtil2.getAllContentsOfType(strict, PropertyReference.class);
		assertEquals(3, references.size());
		var property = propertySet.getOwnedProperties().getFirst();
		for (var reference : references) {
			assertEquals(1, reference.getProperties().size());
			assertEquals(DataRepresentation.INTEGER, AadlBaUtils.getDataRepresentation(reference));
		}
		var upper = references.get(0).getProperties().getFirst();
		assertSame(property.getDefaultValue(), upper.getProperty().getElement());
		assertTrue(upper.getField() instanceof UpperBound);
		var lower = references.get(1).getProperties().getFirst();
		assertSame(property.getDefaultValue(), lower.getProperty().getElement());
		assertTrue(lower.getField() instanceof LowerBound);
		var prefixed = references.get(2).getProperties().getFirst();
		assertSame(property, prefixed.getProperty().getElement());
		assertTrue(prefixed.getField() instanceof UpperBound);
	}
}
